package alimentoanimal.interfaz.entidades;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlModificarEntidad;
import alimentoanimal.control.Errores;
import alimentoanimal.control.ErrorSistema;
import alimentoanimal.entidad.EntidadProductiva;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;

/** PNT-23-02 Modificar entidad (CUS-23). Código (2.01) y estado (2.07) no se editan (VR-06). */
public class Pnt2302ModificarEntidad extends Pantalla {

    /** Aviso de PNT-23-02 estado 4 (CA-05), texto del paso 12 de la especificación. */
    private static final String AVISO_INACTIVA = "La entidad está Inactiva: puede modificar sus datos, "
            + "pero para usarla en partes nuevos debe reactivarla (CUS-25).";

    private final CtrlModificarEntidad ctrl;
    private final EntidadProductiva leida;
    private final FormularioEntidad form = new FormularioEntidad();
    private final JButton guardar;

    Pnt2302ModificarEntidad(VentanaPrincipal ventana, CtrlModificarEntidad ctrl, EntidadProductiva leida) {
        super(ventana);
        this.ctrl = ctrl;
        this.leida = leida;
        form.cargar(leida);
        form.validarAlSalir(this::validarSinBase);
        guardar = boton("2.08", "Guardar", true);
        guardar.addActionListener(e -> guardar());
        JButton cancelar = boton("2.09", "Cancelar", false);
        cancelar.addActionListener(e -> {
            if (puedeSalir()) {
                Pnt2301SeleccionarEntidad.abrir(ventana, 0);              // paso 32
            }
        });
        JLabel aviso = aviso("aviso-inactiva");
        if (!leida.activa()) {
            mostrarAviso(aviso, AVISO_INACTIVA, false);
        }
        JPanel cuerpo = new JPanel(new BorderLayout(0, 8));
        cuerpo.add(aviso, BorderLayout.NORTH);
        cuerpo.add(form, BorderLayout.CENTER);
        add(cuerpo, BorderLayout.NORTH);
        add(botonera(guardar, cancelar), BorderLayout.SOUTH);
    }

    @Override
    public String cus() {
        return "23";
    }

    @Override
    public String titulo() {
        return "Modificar entidad";
    }

    @Override
    public JButton botonPorDefecto() {
        return guardar;
    }

    /** Paso 15: la unicidad solo se comprueba si cambió el nombre o el municipio. */
    private boolean cambioNombreOMunicipio(EntidadProductiva d) {
        return !d.nombre().equalsIgnoreCase(leida.nombre()) || !d.municipio().equals(leida.municipio());
    }

    private Errores validarSinBase() {
        EntidadProductiva d = form.datos();
        try {
            return ctrl.validar(d, d.municipio() != null && cambioNombreOMunicipio(d));
        } catch (ErrorSistema e) {
            return new Errores();
        }
    }

    /** Pasos 16 a 30. */
    private void guardar() {
        EntidadProductiva d = form.datos();
        Errores e = conReintento(Pnt2301SeleccionarEntidad.VEN_ERROR,
                () -> ctrl.validar(d, d.municipio() != null && cambioNombreOMunicipio(d)));
        if (e == null) {
            return;
        }
        form.mostrar(e);                                                  // CA-03, CA-04
        if (e.hay()) {
            return;
        }
        if (!CtrlModificarEntidad.hayCambios(leida, d)) {
            Dialogos.aceptar(this, "VEN-23-04", "MSG-23-14");             // CA-06
            return;
        }
        if (Dialogos.ven(this, "VEN-23-01", "MSG-23-10", new String[] {"Guardar", "Volver"},
                "código", leida.codigo()) != 0) {
            return;                                                       // paso 21
        }
        CtrlModificarEntidad.Guardado g = conReintento(Pnt2301SeleccionarEntidad.VEN_ERROR,
                () -> ctrl.guardar(leida, d));                            // CA-09
        if (g == null) {
            return;
        }
        switch (g.resultado()) {
            case ERRORES -> form.mostrar(g.errores());                    // paso 24
            case MODIFICADA_POR_OTRO -> {                                 // CA-08
                Dialogos.aceptar(this, "VEN-23-05", "MSG-23-13");
                Pnt2301SeleccionarEntidad.abrir(ventana, 0);
            }
            case GUARDADA -> {
                Dialogos.aceptar(this, "VEN-23-02", "MSG-23-11", "código", leida.codigo());
                Pnt2301SeleccionarEntidad.abrir(ventana, leida.id());     // paso 30
            }
        }
    }

    /** Pasos 31 a 33 (también al pulsar «Inicio»): VEN-23-03 si hay cambios sin guardar. */
    @Override
    public boolean puedeSalir() {
        EntidadProductiva d = form.datos();
        boolean cambios = d.tipo() == null || d.municipio() == null || CtrlModificarEntidad.hayCambios(leida, d);
        return !cambios || Dialogos.ven(this, "VEN-23-03", "MSG-23-12",
                new String[] {"Salir", "Seguir editando"}) == 0;
    }
}
