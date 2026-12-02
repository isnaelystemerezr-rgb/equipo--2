package alimentoanimal.interfaz.parametros;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlGestionarParametros;
import alimentoanimal.control.CtrlModificarParametro;
import alimentoanimal.entidad.ParametroNormativo;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.JButton;
import java.awt.BorderLayout;
import java.util.List;

/** PNT-28-01 Seleccionar parámetro a modificar (CUS-28). */
public class Pnt2801SeleccionarParametro extends Pantalla {

    static final String VEN_ERROR = "VEN-28-92";

    /** Pasos 1 a 5. */
    public static void abrir(VentanaPrincipal ventana) {
        if (!CtrlGestionarParametros.tienePermiso("Parámetros normativos > Modificar parámetro")) {
            Dialogos.aceptar(ventana, "VEN-28-91", "MSG-28-91");          // CA-11
            ventana.irAlMenu();
            return;
        }
        Pnt2801SeleccionarParametro p = new Pnt2801SeleccionarParametro(ventana);
        List<ParametroNormativo> todos = p.conReintento(VEN_ERROR, p.ctrl::leer);     // CA-12
        if (todos != null) {
            p.todos = todos;
            p.lista.cargar(todos);
            ventana.mostrar(p);
        }
    }

    private final CtrlModificarParametro ctrl = new CtrlModificarParametro();
    private final PanelListaParametros lista = new PanelListaParametros("28", null);
    private final JButton modificar;
    private List<ParametroNormativo> todos;

    private Pnt2801SeleccionarParametro(VentanaPrincipal ventana) {
        super(ventana);
        modificar = boton("1.04", "Modificar", true);
        modificar.addActionListener(e -> modificar());
        JButton volver = boton("1.05", "Volver", false);
        volver.addActionListener(e -> Pnt2601ParametrosNormativos.volver(ventana));
        lista.alCambiar(() -> modificar.setEnabled(!lista.vacia()));      // CA-01
        add(lista, BorderLayout.CENTER);
        add(botonera(modificar, volver), BorderLayout.SOUTH);
    }

    @Override
    public String cus() {
        return "28";
    }

    @Override
    public String titulo() {
        return "Seleccionar parámetro a modificar";
    }

    @Override
    public JButton botonPorDefecto() {
        return modificar;
    }

    /** Pasos 10 a 14 y 22 a 24: la matriz se edita junta en PNT-28-03; el resto en PNT-28-02. */
    private void modificar() {
        ParametroNormativo p = lista.seleccionado();
        if (p == null) {
            lista.avisarSinSeleccion();                                   // CA-02
            return;
        }
        if (CtrlGestionarParametros.esMatriz(p)) {
            ventana.mostrar(new Pnt2803ModificarMatriz(ventana, ctrl, CtrlGestionarParametros.matriz(todos)));
        } else {
            ventana.mostrar(new Pnt2802ModificarValor(ventana, ctrl, p));
        }
    }

    /**
     * Pasos 32 a 51, comunes a PNT-28-02 y PNT-28-03: aviso de plazos en curso (VEN-28-03), confirmación
     * (VEN-28-01), guardado con control de concurrencia (VEN-28-05) y resultado (VEN-28-02).
     */
    static void confirmarYGuardar(Pantalla p, VentanaPrincipal ventana, CtrlModificarParametro ctrl,
                                  List<ParametroNormativo> params, List<String> nuevos, String vigencia,
                                  String motivo, String nombre, String anterior, String nuevo, String unidad) {
        Integer n = p.conReintento(VEN_ERROR, () -> ctrl.plazosAfectados(params));
        if (n == null) {
            return;
        }
        if (n > 0 && Dialogos.ven(p, "VEN-28-03", "MSG-28-13", new String[] {"Continuar", "Cancelar"}, "n", n) != 0) {
            return;                                                       // paso 36
        }
        String fecha = Formato.fecha(Formato.fecha(vigencia));
        if (Dialogos.ven(p, "VEN-28-01", "MSG-28-11", new String[] {"Confirmar", "Volver"}, "parámetro", nombre,
                "anterior", anterior, "nuevo", nuevo, "unidad", unidad, "fecha", fecha) != 0) {
            return;                                                       // paso 42
        }
        Boolean guardado = p.conReintento(VEN_ERROR, () -> ctrl.guardar(params, nuevos, vigencia, motivo));
        if (guardado == null) {
            return;
        }
        if (!guardado) {
            Dialogos.aceptar(p, "VEN-28-05", "MSG-28-14");                // CA-09
        } else {
            Dialogos.aceptar(p, "VEN-28-02", "MSG-28-12", "parámetro", nombre, "fecha", fecha);
        }
        abrir(ventana);                                                   // paso 51: lista recargada
    }
}
