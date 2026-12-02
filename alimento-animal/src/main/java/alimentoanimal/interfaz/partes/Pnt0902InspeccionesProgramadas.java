package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlProgramarInspeccion;
import alimentoanimal.entidad.OrdenInspeccion;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Pantalla;
import alimentoanimal.interfaz.comun.Tabla;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * PNT-09-02 Inspecciones programadas (CUS-09, pasos 44 a 59): consultar, reprogramar o anular las órdenes, y
 * pasar a registrar el acta (CUS-10). Los botones 7.03 a 7.05 actúan sobre una orden «Programada».
 */
public class Pnt0902InspeccionesProgramadas extends Pantalla {

    /** Pasos 44 a 47. */
    public static void abrir(VentanaPrincipal ventana, String opcion) {
        if (!CtrlProgramarInspeccion.tienePermiso(opcion)) {                                 // CA-15
            Dialogos.aceptar(ventana, "VEN-09-05", "MSG-09-23");
            ventana.menu();
            return;
        }
        Pnt0902InspeccionesProgramadas p = new Pnt0902InspeccionesProgramadas(ventana, new CtrlProgramarInspeccion());
        if (p.recargar()) {
            ventana.mostrar(p);
        } else {
            ventana.menu();
        }
    }

    private final CtrlProgramarInspeccion ctrl;
    private final JComboBox<String> estado = new JComboBox<>(new String[] {CtrlProgramarInspeccion.TODOS,
            CtrlProgramarInspeccion.PROGRAMADA, CtrlProgramarInspeccion.REALIZADA, CtrlProgramarInspeccion.ANULADA});
    private final JLabel aviso = aviso("7.00");
    private final Tabla tabla = new Tabla("N.º de orden", "Parte", "Entidad", "Fecha programada", "Estado");
    private final JButton acta = boton("7.03", "Registrar acta", false);
    private final JButton reprogramar = boton("7.04", "Reprogramar", false);
    private final JButton anular = boton("7.05", "Anular inspección", false);
    private List<OrdenInspeccion> mostradas = new ArrayList<>();

    private Pnt0902InspeccionesProgramadas(VentanaPrincipal ventana, CtrlProgramarInspeccion ctrl) {
        super(ventana);
        this.ctrl = ctrl;
        estado.setName("7.01");
        estado.setSelectedItem(CtrlProgramarInspeccion.PROGRAMADA);
        estado.addActionListener(e -> recargar());
        tabla.setName("7.02");
        tabla.anchos(150, 150, 260, 130, 190);
        tabla.getSelectionModel().addListSelectionListener(e -> alCambiarSeleccion());
        acta.addActionListener(e -> {
            OrdenInspeccion o = elegida();
            if (o != null) Pnt1001InspeccionesPendientes.abrir(ventana, "Registrar acta de inspección", o.id());
        });
        reprogramar.addActionListener(e -> reprogramar());
        anular.addActionListener(e -> anular());
        JButton volver = boton("7.06", "Volver", false);
        volver.addActionListener(e -> ventana.menu());
        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filtros.add(new JLabel("Estado"));
        filtros.add(estado);
        JPanel arriba = new JPanel(new BorderLayout(0, 4));
        arriba.add(filtros, BorderLayout.NORTH);
        arriba.add(aviso, BorderLayout.SOUTH);
        add(arriba, BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(botonera(acta, reprogramar, anular, volver), BorderLayout.SOUTH);
    }

    /** Pasos 45 a 47 y recarga tras reprogramar o anular. */
    boolean recargar() {
        List<OrdenInspeccion> todas = conReintento("VEN-09-09", "MSG-09-21", ctrl::ordenes);
        if (todas == null) {
            return false;
        }
        mostradas = CtrlProgramarInspeccion.filtrar(todas, (String) estado.getSelectedItem());
        List<Object[]> filas = new ArrayList<>();
        for (OrdenInspeccion o : mostradas) {
            filas.add(new Object[] {o.numero(), o.parte().numero(), o.parte().entidad(), Formato.fecha(o.fechaProgramada()),
                    o.estadoTexto()});
        }
        tabla.filas(filas);
        alCambiarSeleccion();
        mostrarAviso(aviso, mostradas.isEmpty() ? Mensajes.texto("MSG-09-14") : null, false);    // CA-10, estado 2
        return true;
    }

    private OrdenInspeccion elegida() {
        int f = tabla.getSelectedRow();
        if (f < 0) {
            mostrarAviso(aviso, Mensajes.texto("MSG-09-15"), true);                         // CA-10, estado 3
            return null;
        }
        return mostradas.get(f);
    }

    /** Paso 46: los botones se habilitan con una orden «Programada» elegida. */
    private void alCambiarSeleccion() {
        int f = tabla.getSelectedRow();
        boolean programada = f >= 0 && mostradas.get(f).estado().equals("Programada");
        acta.setEnabled(programada);
        reprogramar.setEnabled(programada);
        anular.setEnabled(programada);
    }

    /** VEN-10-06 con MSG-10-22: la orden ya no está «Programada»; recarga la lista. */
    private void yaNoProgramada(OrdenInspeccion o, String estadoActual) {
        Dialogos.aceptar(this, "VEN-10-06", "MSG-10-22", "orden", o.numero(), "estado", estadoActual);
        recargar();
    }

    /** Pasos 48 a 50. */
    private void reprogramar() {
        OrdenInspeccion o = elegida();
        if (o == null) {
            return;
        }
        OrdenInspeccion actual = conReintento("VEN-09-09", "MSG-09-21", () -> ctrl.releer(o));
        if (actual == null) {
            return;
        }
        if (!actual.estado().equals("Programada")) {
            yaNoProgramada(o, actual.estadoTexto());
            return;
        }
        ventana.mostrar(new Pnt0903ReprogramarInspeccion(ventana, ctrl, actual, this));
    }

    /** Pasos 56 a 59 (CA-12). */
    private void anular() {
        OrdenInspeccion o = elegida();
        if (o == null || Dialogos.ven(this, "VEN-09-07", "MSG-09-19", new String[] {"Sí, anular", "No"}) != 0) {
            return;
        }
        Optional<String> r = conReintento("VEN-09-09", "MSG-09-21", () -> Optional.ofNullable(ctrl.anular(o)));
        if (r == null) {
            return;
        }
        if (r.isPresent()) {
            yaNoProgramada(o, r.get());
            return;
        }
        recargar();
        mostrarAviso(aviso, Mensajes.texto("MSG-09-20", "número", o.parte().numero()), false);
    }

    @Override
    public String cus() {
        return "09";
    }

    @Override
    public String titulo() {
        return "Inspecciones programadas";
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-09-08", "MSG-09-22", "Ir a inicio de sesión"};
    }
}
