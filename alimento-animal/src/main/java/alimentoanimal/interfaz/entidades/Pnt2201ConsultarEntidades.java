package alimentoanimal.interfaz.entidades;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlConsultarEntidad;
import alimentoanimal.control.CtrlGestionarEntidades;
import alimentoanimal.entidad.EntidadProductiva;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.JButton;
import java.awt.BorderLayout;
import java.util.List;

/** PNT-22-01 Consultar entidades (CUS-22). */
public class Pnt2201ConsultarEntidades extends Pantalla {

    static final String VEN_ERROR = "VEN-22-02";

    /** Pasos 1 a 5. */
    public static void abrir(VentanaPrincipal ventana) {
        if (!CtrlGestionarEntidades.tienePermiso("Entidades productivas > Consultar entidad")) {
            Dialogos.aceptar(ventana, "VEN-22-91", "MSG-22-91");          // CA-05
            ventana.irAlMenu();
            return;
        }
        Pnt2201ConsultarEntidades p = new Pnt2201ConsultarEntidades(ventana);
        List<EntidadProductiva> todas = p.conReintento(VEN_ERROR, p.ctrl::leer);
        if (todas != null) {
            p.lista.cargar(todas);
            ventana.mostrar(p);
        }
    }

    private final CtrlConsultarEntidad ctrl = new CtrlConsultarEntidad();
    private final PanelListaEntidades lista =
            new PanelListaEntidades("22", CtrlGestionarEntidades.ESTADO_ACTIVAS, false, true);
    private final JButton verDetalle;

    private Pnt2201ConsultarEntidades(VentanaPrincipal ventana) {
        super(ventana);
        verDetalle = boton("1.05", "Ver detalle", true);
        verDetalle.addActionListener(e -> verDetalle());
        JButton volver = boton("1.06", "Volver", false);
        volver.addActionListener(e -> Pnt2001EntidadesOperaciones.volver(ventana));
        lista.alCambiar(() -> verDetalle.setEnabled(!lista.vacia()));     // CA-01
        add(lista, BorderLayout.CENTER);
        add(botonera(verDetalle, volver), BorderLayout.SOUTH);
    }

    @Override
    public String cus() {
        return "22";
    }

    @Override
    public String titulo() {
        return "Consultar entidades";
    }

    @Override
    public JButton botonPorDefecto() {
        return verDetalle;
    }

    /** Pasos 10 a 15. */
    private void verDetalle() {
        EntidadProductiva e = lista.seleccionada();
        if (e == null) {
            lista.avisarSinSeleccion();                                   // CA-02
            return;
        }
        CtrlConsultarEntidad.Detalle d = conReintento(VEN_ERROR, () -> ctrl.detalle(e.id()));   // CA-03
        if (d != null) {
            ventana.mostrar(new Pnt2202DetalleEntidad(ventana, this, d));
        }
    }
}
