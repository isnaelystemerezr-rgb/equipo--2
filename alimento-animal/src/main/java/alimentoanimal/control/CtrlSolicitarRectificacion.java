package alimentoanimal.control;

import alimentoanimal.app.Sesion;
import alimentoanimal.datos.Conexion;
import alimentoanimal.datos.DocumentoDAO;
import alimentoanimal.datos.ObjecionDAO;
import alimentoanimal.datos.ParametroDAO;
import alimentoanimal.datos.ParteDAO;
import alimentoanimal.documentos.NotificacionObjecion;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.Parte;
import alimentoanimal.entidad.Rol;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * CUS-03 Solicitar rectificación de datos («extend» de CUS-02 con el resultado «Objetar»). Valida motivos,
 * señalamientos y explicación (VR-01 a VR-03) y, en una transacción, guarda la objeción, deja el parte
 * «Objetado» y guarda la notificación DOC-03-01 (VR-04 a VR-06). Errores: E-0301 (guardar), E-0302 (lecturas).
 */
public class CtrlSolicitarRectificacion {

    public static final int MAX_SENALAMIENTOS = 10;

    private int horasPlazo = 48;

    /** Paso 2 (CA-09): solo el grupo Especialista. */
    public static boolean tienePermiso(String opcion) {
        return Autorizacion.tieneRol(Rol.ESPECIALISTA, opcion);
    }

    /** Estado al abrir: si el parte ya no está «Recibido», cuántas objeciones tuvo y el plazo que se mostrará. */
    public record Inicio(String estadoActual, int objecionesPrevias, LocalDateTime plazo) {}

    /** Pasos 3 a 5. */
    public Inicio iniciar(Parte p) throws ErrorSistema {
        try {
            Map<String, BigDecimal> param = ParametroDAO.vigentes(List.of("PLAZO_RECTIF_H"));
            horasPlazo = param.getOrDefault("PLAZO_RECTIF_H", BigDecimal.valueOf(48)).intValue();
            Parte actual = ParteDAO.porId(p.id());
            String estado = "Recibido".equals(actual.estado()) ? null : actual.estadoTexto();
            return new Inicio(estado, ObjecionDAO.contar(p.id()), plazo(LocalDateTime.now()));
        } catch (SQLException e) {
            throw new ErrorSistema("E-0302", e);
        }
    }

    /** VR-04: fecha-hora más PLAZO_RECTIF_H horas corridas (1.05). */
    public LocalDateTime plazo(LocalDateTime desde) {
        return desde.plusHours(horasPlazo);
    }

    /**
     * Pasos 13-14: VR-01 (1.02), VR-02 (1.03) y VR-03 (1.04). {@code senalamientos}: filas sección –
     * descripción; las filas vacías se ignoran.
     */
    public static Errores validar(boolean[] motivos, List<String[]> senalamientos, String explicacion) {
        Errores e = new Errores();
        boolean alguno = false;
        for (boolean m : motivos) alguno |= m;
        if (!alguno) e.agregar("1.02", Mensajes.texto("MSG-03-01"));
        List<String[]> filas = filasEscritas(senalamientos);
        Set<String> secciones = new HashSet<>();
        if (filas.isEmpty()) e.agregar("1.03", Mensajes.texto("MSG-03-02"));
        if (filas.size() > MAX_SENALAMIENTOS) e.agregar("1.03", Mensajes.texto("MSG-03-14"));
        for (String[] f : filas) {
            String seccion = Formato.texto(f[0]);
            String descripcion = Formato.texto(f[1]);
            if (!Listas.SECCIONES_PARTE.contains(seccion)) {
                e.agregar("1.03", Mensajes.texto("MSG-03-05"));
            } else if (!seccion.equals(Listas.SECCION_OTRO) && !secciones.add(seccion)) {
                e.agregar("1.03", Mensajes.texto("MSG-03-06", "sección", seccion));
            }
            if (descripcion.length() < 10 || descripcion.length() > 300) {
                e.agregar("1.03", Mensajes.texto("MSG-03-03"));
            }
        }
        String t = Formato.texto(explicacion);
        if (t.length() < 20 || t.length() > 500 || t.split(" ").length < 5) {
            e.agregar("1.04", Mensajes.texto("MSG-03-04"));
        }
        return e;
    }

    private static List<String[]> filasEscritas(List<String[]> filas) {
        List<String[]> r = new ArrayList<>();
        for (String[] f : filas) {
            if (!Formato.texto(f[0]).isEmpty() || !Formato.texto(f[1]).isEmpty()) r.add(f);
        }
        return r;
    }

    /** La objeción guardada, o el estado que impidió guardarla (CA-04). */
    public record Objetada(String numero, LocalDateTime fechaLimite, byte[] pdf, String archivo, String estadoActual) {}

    /**
     * Pasos 19 a 22 en una transacción: con el parte bloqueado comprueba que siga «Recibido» (VR-05), guarda la
     * objeción (la base pone el número NOB) y sus señalamientos, deja el parte «Objetado» con la notificación en
     * el historial y guarda DOC-03-01.
     */
    public Objetada objetar(Parte p, boolean[] motivos, List<String[]> senalamientos, String explicacion)
            throws ErrorSistema {
        String usuario = Sesion.usuario();
        List<String[]> filas = filasEscritas(senalamientos);
        try {
            return Conexion.transaccion(usuario, con -> {
                String estado = ObjecionDAO.bloquearParte(con, p.id());
                if (!"Recibido".equals(estado)) {
                    return new Objetada(null, null, null, null, ParteDAO.porId(con, p.id()).estadoTexto());
                }
                int numeroDeObjecion = ObjecionDAO.contar(con, p.id()) + 1;
                ObjecionDAO.Emitida o = ObjecionDAO.insertar(con, p.id(), motivos, Formato.texto(explicacion),
                        horasPlazo, usuario);
                List<String[]> limpias = new ArrayList<>();
                for (String[] f : filas) {
                    String[] x = {Formato.texto(f[0]), Formato.texto(f[1])};
                    ObjecionDAO.insertarSenalamiento(con, o.id(), x[0], x[1]);
                    limpias.add(x);
                }
                Conexion.fijar(con, "app.observaciones", "Objeción " + o.numero());
                ObjecionDAO.cambiarEstado(con, p.id(), "Objetado");
                List<String> textos = new ArrayList<>();
                for (int i = 0; i < motivos.length; i++) if (motivos[i]) textos.add(Listas.MOTIVOS_OBJECION.get(i));
                byte[] pdf = NotificacionObjecion.generar(o.numero(), numeroDeObjecion, p, textos, limpias,
                        Formato.texto(explicacion), o.emitida(), o.fechaLimite(), Sesion.nombre() + " (" + usuario + ")");
                String archivo = NotificacionObjecion.nombreArchivo(o.numero());
                DocumentoDAO.insertarDeParte(con, "DOC-03-01", o.numero(), p.id(), archivo, "PDF", pdf, usuario);
                return new Objetada(o.numero(), o.fechaLimite(), pdf, archivo, null);
            });
        } catch (SQLException e) {
            throw new ErrorSistema("E-0301", e);
        }
    }
}
