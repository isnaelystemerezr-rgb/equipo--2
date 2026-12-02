package alimentoanimal.interfaz.entidades;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlGestionarEntidades;
import alimentoanimal.control.CtrlModificarEntidad;
import alimentoanimal.entidad.EntidadProductiva;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.JButton;
import java.awt.BorderLayout;
import java.util.List;

/** PNT-23-01 Seleccionar entidad a modificar (CUS-23). */
public class Pnt2301SeleccionarEntidad extends Pantalla {

    static final String VEN_ERROR = "VEN-23-06";

    /** Pasos 1 a 4. Con {@code idMarcada} distinto de 0 vuelve con esa fila seleccionada (paso 30). */
    public static void abrir(VentanaPrincipal ventana, int idMarcada) {
        if (!CtrlGestionarEntidades.tienePermiso("Entidades productivas > Modificar entidad")) {
            Dialogos.aceptar(ventana, "VEN-23-91", "MSG-23-91");          // CA-11
            ventana.irAlMenu();
            return;
        }
        Pnt2301SeleccionarEntidad p = new Pnt2301SeleccionarEntidad(ventana);
        List<EntidadProductiva> todas = p.conReintento(VEN_ERROR, p.ctrl::leer);
        if (todas != null) {
            p.lista.cargar(todas);
            if (idMarcada != 0) {
                p.lista.seleccionar(idMarcada);
            }
            ventana.mostrar(p);
        }
    }

    private final CtrlModificarEntidad ctrl = new CtrlModificarEntidad();
    private final PanelListaEntidades lista =
            new PanelListaEntidades("23", CtrlGestionarEntidades.ESTADO_ACTIVAS, false, false);
    private final JButton modificar;

    private Pnt2301SeleccionarEntidad(VentanaPrincipal ventana) {
        super(ventana);
        modificar = boton("1.05", "Modificar", true);
        modificar.addActionListener(e -> modificar());
        JButton volver = boton("1.06", "Volver", false);
        volver.addActionListener(e -> Pnt2001EntidadesOperaciones.volver(ventana));
        lista.alCambiar(() -> modificar.setEnabled(!lista.vacia()));      // CA-01
        add(lista, BorderLayout.CENTER);
        add(botonera(modificar, volver), BorderLayout.SOUTH);
    }

    @Override
    public String cus() {
        return "23";
    }

    @Override
    public String titulo() {
        return "Seleccionar entidad a modificar";
    }

    @Override
    public JButton botonPorDefecto() {
        return modificar;
    }

    /** Pasos 7 a 12. */
    private void modificar() {
        EntidadProductiva e = lista.seleccionada();
        if (e == null) {
            lista.avisarSinSeleccion();                                   // CA-02
            return;
        }
        EntidadProductiva leida = conReintento(VEN_ERROR, () -> ctrl.cargar(e.id()));
        if (leida != null) {
            ventana.mostrar(new Pnt2302ModificarEntidad(ventana, ctrl, leida));
        }
    }
}
