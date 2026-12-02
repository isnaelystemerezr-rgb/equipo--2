package alimentoanimal.interfaz.entidades;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlDesactivarEntidad;
import alimentoanimal.control.CtrlGestionarEntidades;
import alimentoanimal.entidad.EntidadProductiva;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.JButton;
import java.awt.BorderLayout;
import java.util.List;

/** PNT-24-01 Desactivar entidad (CUS-24). No existe botón de eliminar (VR-05). */
public class Pnt2401DesactivarEntidad extends Pantalla {

    private static final String VEN_ERROR = "VEN-24-06";

    /** Pasos 1 a 5. */
    public static void abrir(VentanaPrincipal ventana) {
        if (!CtrlGestionarEntidades.tienePermiso("Entidades productivas > Desactivar entidad")) {
            Dialogos.aceptar(ventana, "VEN-24-91", "MSG-24-91");          // CA-08
            ventana.irAlMenu();
            return;
        }
        Pnt2401DesactivarEntidad p = new Pnt2401DesactivarEntidad(ventana);
        if (p.recargar()) {
            ventana.mostrar(p);
        }
    }

    private final CtrlDesactivarEntidad ctrl = new CtrlDesactivarEntidad();
    private final PanelListaEntidades lista =
            new PanelListaEntidades("24", CtrlGestionarEntidades.ESTADO_ACTIVAS, true, false);
    private final JButton desactivar;

    private Pnt2401DesactivarEntidad(VentanaPrincipal ventana) {
        super(ventana);
        desactivar = boton("1.05", "Desactivar", true);
        desactivar.addActionListener(e -> desactivar());
        JButton volver = boton("1.06", "Volver", false);
        volver.addActionListener(e -> Pnt2001EntidadesOperaciones.volver(ventana));
        lista.alCambiar(() -> desactivar.setEnabled(!lista.vacia()));     // CA-01
        add(lista, BorderLayout.CENTER);
        add(botonera(desactivar, volver), BorderLayout.SOUTH);
    }

    private boolean recargar() {
        List<EntidadProductiva> todas = conReintento(VEN_ERROR, ctrl::leer);
        if (todas != null) {
            lista.cargar(todas);
        }
        return todas != null;
    }

    @Override
    public String cus() {
        return "24";
    }

    @Override
    public String titulo() {
        return "Desactivar entidad";
    }

    @Override
    public JButton botonPorDefecto() {
        return desactivar;
    }

    /** Pasos 8 a 28. */
    private void desactivar() {
        EntidadProductiva e = lista.seleccionada();
        if (e == null) {
            lista.avisarSinSeleccion();                                   // VR-01
            return;
        }
        Boolean activa = conReintento(VEN_ERROR, () -> ctrl.sigueActiva(e));
        if (activa == null) {
            return;
        }
        if (!activa) {
            yaInactiva(e);                                                // CA-04
            return;
        }
        Integer enCurso = conReintento(VEN_ERROR, () -> ctrl.partesEnCurso(e));
        if (enCurso == null) {
            return;
        }
        if (enCurso > 0 && Dialogos.ven(this, "VEN-24-01", "MSG-24-04", new String[] {"Continuar", "Cancelar"},
                "código", e.codigo(), "n", enCurso) != 0) {
            return;                                                       // CA-03, paso 14
        }
        if (Dialogos.ven(this, "VEN-24-02", "MSG-24-05", new String[] {"Desactivar", "Cancelar"},
                "código", e.codigo()) != 0) {
            return;                                                       // paso 18
        }
        Boolean hecho = conReintento(VEN_ERROR, () -> ctrl.desactivar(e));   // CA-06
        if (hecho == null) {
            return;
        }
        if (!hecho) {
            yaInactiva(e);                                                // paso 20
            return;
        }
        Dialogos.aceptar(this, "VEN-24-03", "MSG-24-06", "código", e.codigo());
        recargar();                                                       // paso 28
    }

    /** VEN-24-04 (MSG-24-08) y recarga la lista, que indica MSG-24-03. */
    private void yaInactiva(EntidadProductiva e) {
        Dialogos.aceptar(this, "VEN-24-04", "MSG-24-08");
        recargar();
        lista.mostrarAviso(Mensajes.texto("MSG-24-03", "código", e.codigo()), true);
    }
}
