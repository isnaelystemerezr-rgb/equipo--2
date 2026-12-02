package alimentoanimal.interfaz.parametros;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlConsultarParametros;
import alimentoanimal.control.CtrlGestionarParametros;
import alimentoanimal.entidad.ParametroNormativo;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.JButton;
import java.awt.BorderLayout;
import java.util.List;

/** PNT-27-01 Consultar parámetros (CUS-27). */
public class Pnt2701ConsultarParametros extends Pantalla {

    static final String VEN_ERROR = "VEN-27-92";

    /** Pasos 1 a 7. */
    public static void abrir(VentanaPrincipal ventana) {
        if (!CtrlGestionarParametros.tienePermiso("Parámetros normativos > Consultar parámetros")) {
            Dialogos.aceptar(ventana, "VEN-27-91", "MSG-27-91");          // CA-05
            ventana.irAlMenu();
            return;
        }
        Pnt2701ConsultarParametros p = new Pnt2701ConsultarParametros(ventana);
        List<ParametroNormativo> todos = p.conReintento(VEN_ERROR, p.ctrl::leer);     // CA-06
        if (todos != null) {
            p.lista.cargar(todos);
            ventana.mostrar(p);
        }
    }

    private final CtrlConsultarParametros ctrl = new CtrlConsultarParametros();
    private final PanelListaParametros lista = new PanelListaParametros("27", ctrl::errorBusqueda);
    private final JButton verDetalle;

    private Pnt2701ConsultarParametros(VentanaPrincipal ventana) {
        super(ventana);
        verDetalle = boton("1.04", "Ver detalle", true);
        verDetalle.addActionListener(e -> verDetalle());
        JButton volver = boton("1.05", "Volver", false);
        volver.addActionListener(e -> Pnt2601ParametrosNormativos.volver(ventana));     // paso 25
        lista.alCambiar(() -> verDetalle.setEnabled(!lista.vacia()));                    // CA-01
        add(lista, BorderLayout.CENTER);
        add(botonera(verDetalle, volver), BorderLayout.SOUTH);
    }

    @Override
    public String cus() {
        return "27";
    }

    @Override
    public String titulo() {
        return "Consultar parámetros";
    }

    @Override
    public JButton botonPorDefecto() {
        return verDetalle;
    }

    /** Pasos 15 a 20. */
    private void verDetalle() {
        ParametroNormativo p = lista.seleccionado();
        if (p == null) {
            lista.avisarSinSeleccion();                                   // CA-02
            return;
        }
        ParametroNormativo actual = conReintento(VEN_ERROR, () -> ctrl.releer(p));
        if (actual == null) {
            return;
        }
        List<ParametroNormativo> matriz = null;
        if (CtrlGestionarParametros.esMatriz(actual)) {
            matriz = conReintento(VEN_ERROR, ctrl::matriz);
            if (matriz == null) {
                return;
            }
        }
        ventana.mostrar(new Pnt2702DetalleParametro(ventana, this, actual, matriz));
    }
}
