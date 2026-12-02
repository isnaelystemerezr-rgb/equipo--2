package alimentoanimal.app;

import alimentoanimal.datos.ParametroDAO;
import alimentoanimal.datos.RegistroAccesoDAO;
import alimentoanimal.entidad.Rol;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.VenSesionPorExpirar;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import java.awt.AWTEvent;
import java.awt.Toolkit;
import java.awt.Window;
import java.sql.SQLException;

/**
 * Sesión del usuario (CUS-32 y CUS-33, pasos 20 a 43): quién es, con qué rol entró y el contador de
 * inactividad. Cada tecla o clic cuenta como actividad (paso 25). Faltando AVISO_SESION_MIN minutos
 * muestra VEN-32-01/33-01; al llegar a TIMEOUT_SESION_MIN cierra la sesión (VEN-NN-90 o VEN-32-02/33-02).
 */
public final class Sesion {

    /** Cada cuánto, como mínimo, se anota la actividad en registro_acceso (latido), en milisegundos. */
    private static final long LATIDO_MS = 60_000;

    private static VentanaPrincipal ventana;
    private static String usuario;
    private static String nombre;
    private static Rol rol;
    private static long idAcceso;
    private static long limiteMs;
    private static long avisoMs;
    private static long ultimaActividad;
    private static long ultimoLatido;
    private static int generacion;
    private static Timer reloj;
    private static VenSesionPorExpirar aviso;

    private Sesion() {}

    /** Se llama una vez al arrancar: escucha teclado y ratón de toda la aplicación. */
    public static void instalar(VentanaPrincipal v) {
        ventana = v;
        Toolkit.getDefaultToolkit().addAWTEventListener(e -> actividad(),
                AWTEvent.KEY_EVENT_MASK | AWTEvent.MOUSE_EVENT_MASK);
    }

    /** Paso 20: abre la sesión y arranca el contador con los parámetros de CUS-27. */
    public static void abrir(String usuarioDa, String nombreDa, Rol rolDa, long id) throws SQLException {
        int minutos = ParametroDAO.vigente("TIMEOUT_SESION_MIN").intValue();
        int avisoMinutos = ParametroDAO.vigente("AVISO_SESION_MIN").intValue();
        usuario = usuarioDa;
        nombre = nombreDa;
        rol = rolDa;
        idAcceso = id;
        limiteMs = minutos * 60_000L;
        avisoMs = avisoMinutos * 60_000L;
        ultimaActividad = System.currentTimeMillis();
        ultimoLatido = ultimaActividad;
        reloj = new Timer(1000, e -> tic());
        reloj.start();
    }

    public static boolean abierta() {
        return usuario != null;
    }

    public static String usuario() {
        return usuario;
    }

    public static String nombre() {
        return nombre;
    }

    public static Rol rol() {
        return rol;
    }

    /** Cambia cada vez que termina una sesión; lo usan las ventanas para saber si quedaron huérfanas. */
    public static int generacion() {
        return generacion;
    }

    /** Pasos 25-26: cualquier acción reinicia el contador (salvo dentro del aviso, que tiene su botón). */
    private static void actividad() {
        if (!abierta() || (aviso != null && aviso.isVisible())) {
            return;
        }
        long ahora = System.currentTimeMillis();
        ultimaActividad = ahora;
        if (ahora - ultimoLatido >= LATIDO_MS) {
            ultimoLatido = ahora;
            latido();
        }
    }

    /** Anota la actividad en la base. Si la sesión ya no está abierta, la cerraron desde otro equipo (VEN-32-05). */
    private static void latido() {
        long id = idAcceso;
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                return RegistroAccesoDAO.latido(id);
            }

            @Override
            protected void done() {
                try {
                    if (!get() && abierta() && id == idAcceso) {
                        expirar(false);
                    }
                } catch (Exception e) {
                    System.err.println("No se pudo anotar la actividad de la sesión: " + e);
                }
            }
        }.execute();
    }

    private static void tic() {
        if (!abierta()) {
            return;
        }
        long inactivo = System.currentTimeMillis() - ultimaActividad;
        if (inactivo >= limiteMs) {
            expirar(true);
        } else if (inactivo >= limiteMs - avisoMs && (aviso == null || !aviso.isVisible())) {
            // Paso 28: VEN-32-01 / VEN-33-01 con la cuenta regresiva.
            aviso = new VenSesionPorExpirar(ventana, rol.cus, ultimaActividad + limiteMs);
            SwingUtilities.invokeLater(() -> {
                if (abierta()) {
                    aviso.setVisible(true);
                }
            });
        }
    }

    /** Paso 30: «Continuar sesión» reinicia el contador. */
    public static void continuar() {
        ultimaActividad = System.currentTimeMillis();
    }

    /**
     * Pasos 31-34: cierra la sesión por inactividad, descarta lo no guardado y muestra la ventana de
     * sesión expirada de la pantalla en que estaba (VEN-NN-90, VEN-01-12…) o, si no la tiene, VEN-32-02/33-02.
     */
    static void expirar(boolean anotar) {
        Rol r = rol;
        String[] propia = ventana.actual().sesionExpirada();
        long id = idAcceso;
        terminar();
        if (anotar) {
            try {
                RegistroAccesoDAO.cerrar(id, "Expirada");
            } catch (SQLException e) {
                System.err.println("No se pudo anotar el cierre de la sesión: " + e);
            }
        }
        String ven;
        String msg;
        String[] boton;
        if (propia != null) {
            ven = propia[0];
            msg = propia[1];
            boton = new String[] {propia[2]};
        } else {
            ven = "VEN-" + r.cus + "-02";
            msg = "MSG-" + r.cus + "-08";
            boton = new String[] {"Ir al inicio de sesión"};
        }
        String venFinal = ven;
        String msgFinal = msg;
        SwingUtilities.invokeLater(() -> {
            Dialogos.ven(ventana, venFinal, msgFinal, boton);
            ventana.irAInicioSesion(r);
        });
    }

    /** Pasos 35-43: «Cerrar sesión» pide confirmación (VEN-32-03/33-03) y confirma el cierre (VEN-32-04/33-04). */
    public static void solicitarCierre() {
        if (!abierta()) {
            return;
        }
        Rol r = rol;
        int respuesta = Dialogos.ven(ventana, "VEN-" + r.cus + "-03", "MSG-" + r.cus + "-09",
                new String[] {"Sí, cerrar sesión", "No"});
        if (respuesta != 0 || !abierta()) {
            return;
        }
        long id = idAcceso;
        terminar();
        try {
            RegistroAccesoDAO.cerrar(id, "Cierre voluntario");
        } catch (SQLException e) {
            System.err.println("No se pudo anotar el cierre de la sesión: " + e);
        }
        Dialogos.aceptar(ventana, "VEN-" + r.cus + "-04", "MSG-" + r.cus + "-10");
        ventana.irAInicioSesion(r);
    }

    /** Olvida la sesión y cierra cualquier ventana emergente que quedara abierta. */
    private static void terminar() {
        if (reloj != null) {
            reloj.stop();
        }
        usuario = null;
        nombre = null;
        rol = null;
        idAcceso = 0;
        generacion++;
        for (Window w : ventana.getOwnedWindows()) {
            w.dispose();
        }
    }
}
