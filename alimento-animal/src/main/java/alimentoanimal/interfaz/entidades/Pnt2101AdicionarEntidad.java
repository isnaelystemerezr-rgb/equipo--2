package alimentoanimal.interfaz.entidades;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlAdicionarEntidad;
import alimentoanimal.control.CtrlGestionarEntidades;
import alimentoanimal.control.Errores;
import alimentoanimal.control.ErrorSistema;
import alimentoanimal.entidad.EntidadProductiva;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.JButton;
import java.awt.BorderLayout;

/** PNT-21-01 Adicionar entidad (CUS-21). */
public class Pnt2101AdicionarEntidad extends Pantalla {

    private static final String VEN_ERROR = "VEN-21-04";

    /** Pasos 1 a 5: permiso, siguiente código libre y formulario vacío. */
    public static void abrir(VentanaPrincipal ventana) {
        if (!CtrlGestionarEntidades.tienePermiso("Entidades productivas > Adicionar entidad")) {
            Dialogos.aceptar(ventana, "VEN-21-91", "MSG-21-91");          // CA-07
            ventana.irAlMenu();
            return;
        }
        Pnt2101AdicionarEntidad p = new Pnt2101AdicionarEntidad(ventana);
        String[] codigo = new String[1];
        Boolean leido = p.conReintento(VEN_ERROR, () -> {
            codigo[0] = p.ctrl.siguienteCodigo();
            return true;
        });
        if (leido == null) {
            return;                                                       // canceló: sigue donde estaba
        }
        if (codigo[0] == null) {
            Dialogos.aceptar(ventana, "VEN-21-05", "MSG-21-13");          // CA-05: códigos agotados
            Pnt2001EntidadesOperaciones.volver(ventana);
            return;
        }
        p.form.nueva(codigo[0]);
        ventana.mostrar(p);
        p.form.enfocar();
    }

    private final CtrlAdicionarEntidad ctrl = new CtrlAdicionarEntidad();
    private final FormularioEntidad form = new FormularioEntidad();
    private final JButton guardar;

    private Pnt2101AdicionarEntidad(VentanaPrincipal ventana) {
        super(ventana);
        form.validarAlSalir(this::validarSinBase);
        guardar = boton("2.08", "Guardar", true);
        guardar.addActionListener(e -> guardar());
        JButton cancelar = boton("2.09", "Cancelar", false);
        cancelar.addActionListener(e -> {
            if (puedeSalir()) {
                Pnt2001EntidadesOperaciones.volver(ventana);
            }
        });
        add(form, BorderLayout.NORTH);
        add(botonera(guardar, cancelar), BorderLayout.SOUTH);
    }

    @Override
    public String cus() {
        return "21";
    }

    @Override
    public String titulo() {
        return "Adicionar entidad";
    }

    @Override
    public JButton botonPorDefecto() {
        return guardar;
    }

    /** Validación en línea (paso 7-10); si la base no responde, se valida de nuevo al guardar. */
    private Errores validarSinBase() {
        try {
            return ctrl.validar(form.datos(), true);
        } catch (ErrorSistema e) {
            return new Errores();
        }
    }

    /** Pasos 11 a 27. */
    private void guardar() {
        EntidadProductiva d = form.datos();
        Errores e = conReintento(VEN_ERROR, () -> ctrl.validar(d, true));
        if (e == null) {
            return;
        }
        form.mostrar(e);                                                  // CA-01, CA-02
        if (e.hay()) {
            return;
        }
        String codigoMostrado = form.codigo();
        int b = Dialogos.ven(this, "VEN-21-01", "MSG-21-10", new String[] {"Guardar", "Volver"},
                "código", codigoMostrado);
        if (b != 0) {
            return;                                                       // paso 16
        }
        CtrlAdicionarEntidad.Guardado g = conReintento(VEN_ERROR, () -> ctrl.guardar(d));   // CA-04
        if (g == null) {
            return;
        }
        if (g.codigosAgotados()) {
            Dialogos.aceptar(this, "VEN-21-05", "MSG-21-13");
            Pnt2001EntidadesOperaciones.volver(ventana);
            return;
        }
        if (g.errores() != null) {
            form.mostrar(g.errores());                                    // paso 19: otro la creó entretanto
            return;
        }
        int r = Dialogos.ven(this, "VEN-21-02", "MSG-21-11", new String[] {"Aceptar", "Adicionar otra"},
                "código", g.codigo());
        if (r == 1) {
            abrir(ventana);                                               // paso 27
        } else {
            Pnt2001EntidadesOperaciones.volver(ventana);                  // paso 25
        }
    }

    /** Pasos 28 a 30 (también al pulsar «Inicio»): VEN-21-03 si hay datos escritos. */
    @Override
    public boolean puedeSalir() {
        return !form.hayDatos() || Dialogos.ven(this, "VEN-21-03", "MSG-21-12",
                new String[] {"Salir", "Seguir editando"}) == 0;
    }
}
