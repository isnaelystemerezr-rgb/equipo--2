package alimentoanimal.interfaz.entidades;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlGestionarEntidades;
import alimentoanimal.control.CtrlReactivarEntidad;
import alimentoanimal.entidad.EntidadProductiva;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.JButton;
import java.awt.BorderLayout;
import java.util.List;

/** PNT-25-01 Reactivar entidad (CUS-25). */
public class Pnt2501ReactivarEntidad extends Pantalla {

    private static final String VEN_ERROR = "VEN-25-05";

    /** Pasos 1 a 5. */
    public static void abrir(VentanaPrincipal ventana) {
        if (!CtrlGestionarEntidades.tienePermiso("Entidades productivas > Reactivar entidad")) {
            Dialogos.aceptar(ventana, "VEN-25-91", "MSG-25-91");          // CA-07
            ventana.irAlMenu();
            return;
        }
        Pnt2501ReactivarEntidad p = new Pnt2501ReactivarEntidad(ventana);
        if (p.recargar()) {
            ventana.mostrar(p);
        }
    }

    private final CtrlReactivarEntidad ctrl = new CtrlReactivarEntidad();
    private final PanelListaEntidades lista =
            new PanelListaEntidades("25", CtrlGestionarEntidades.ESTADO_INACTIVAS, true, false);
    private final JButton reactivar;

    private Pnt2501ReactivarEntidad(VentanaPrincipal ventana) {
        super(ventana);
        reactivar = boton("1.05", "Reactivar", true);
        reactivar.addActionListener(e -> reactivar());
        JButton volver = boton("1.06", "Volver", false);
        volver.addActionListener(e -> Pnt2001EntidadesOperaciones.volver(ventana));
        lista.alCambiar(() -> reactivar.setEnabled(!lista.vacia()));      // CA-01
        add(lista, BorderLayout.CENTER);
        add(botonera(reactivar, volver), BorderLayout.SOUTH);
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
        return "25";
    }

    @Override
    public String titulo() {
        return "Reactivar entidad";
    }

    @Override
    public JButton botonPorDefecto() {
        return reactivar;
    }

    /** Pasos 8 a 23. VR-02 y VR-03 se comprueban al pulsar y otra vez al confirmar (paso 16). */
    private void reactivar() {
        EntidadProductiva e = lista.seleccionada();
        if (e == null) {
            lista.avisarSinSeleccion();                                   // CA-02
            return;
        }
        if (!puedeReactivarse(e)) {
            return;
        }
        if (Dialogos.ven(this, "VEN-25-01", "MSG-25-04", new String[] {"Reactivar", "Cancelar"},
                "código", e.codigo()) != 0) {
            return;                                                       // paso 14
        }
        if (!puedeReactivarse(e)) {
            return;
        }
        Boolean hecho = conReintento(VEN_ERROR, () -> ctrl.reactivar(e));    // CA-05
        if (hecho == null) {
            return;
        }
        if (!hecho) {
            yaActiva(e);
            return;
        }
        Dialogos.aceptar(this, "VEN-25-02", "MSG-25-05", "código", e.codigo());
        recargar();                                                       // paso 23
    }

    /** VR-02 (sigue inactiva) y VR-03 (no hay otra activa con el mismo nombre y municipio). */
    private boolean puedeReactivarse(EntidadProductiva e) {
        Boolean inactiva = conReintento(VEN_ERROR, () -> ctrl.sigueInactiva(e));
        if (inactiva == null) {
            return false;
        }
        if (!inactiva) {
            yaActiva(e);                                                  // CA-03
            return false;
        }
        String[] otra = new String[1];
        Boolean leido = conReintento(VEN_ERROR, () -> {
            otra[0] = ctrl.activaConMismoNombre(e);
            return true;
        });
        if (leido == null) {
            return false;
        }
        if (otra[0] != null) {                                            // CA-04
            Dialogos.aceptar(this, "VEN-25-04", "MSG-25-06", "nombre", e.nombre(), "municipio", e.municipio(),
                    "código", otra[0]);
            return false;
        }
        return true;
    }

    private void yaActiva(EntidadProductiva e) {
        Dialogos.aceptar(this, "VEN-25-03", "MSG-25-03", "código", e.codigo());
        recargar();
    }
}
