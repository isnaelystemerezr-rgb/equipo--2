package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlRegistrarActa;
import alimentoanimal.entidad.OrdenInspeccion;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Pantalla;
import alimentoanimal.interfaz.comun.Tabla;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

/** PNT-10-01 Inspecciones pendientes de acta (CUS-10, pasos 1 a 12). */
public class Pnt1001InspeccionesPendientes extends Pantalla {

    /** Pasos 1 a 5 desde el menú. */
    public static void abrir(VentanaPrincipal ventana, String opcion) {
        abrir(ventana, opcion, 0);
    }

    /** Desde «Registrar acta» (7.03) de PNT-09-02: la fila de esa orden aparece seleccionada. */
    static void abrir(VentanaPrincipal ventana, String opcion, int idOrden) {
        if (!CtrlRegistrarActa.tienePermiso(opcion)) {                                       // CA-14
            Dialogos.aceptar(ventana, "VEN-10-09", "MSG-10-25");
            ventana.menu();
            return;
        }
        Pnt1001InspeccionesPendientes p = new Pnt1001InspeccionesPendientes(ventana, new CtrlRegistrarActa());
        if (!p.recargar()) {
            ventana.menu();
            return;
        }
        for (int i = 0; i < p.mostradas.size(); i++) {
            if (p.mostradas.get(i).id() == idOrden) p.tabla.setRowSelectionInterval(i, i);
        }
        ventana.mostrar(p);
    }

    private final CtrlRegistrarActa ctrl;
    private final JLabel aviso = aviso("1.00");
    private final Tabla tabla = new Tabla("N.º de orden", "Parte", "Entidad", "Fecha de orden", "Estado");
    private final JButton registrar = boton("1.02", "Registrar acta", true);
    private List<OrdenInspeccion> mostradas = new ArrayList<>();

    private Pnt1001InspeccionesPendientes(VentanaPrincipal ventana, CtrlRegistrarActa ctrl) {
        super(ventana);
        this.ctrl = ctrl;
        tabla.setName("1.01");
        tabla.anchos(150, 150, 280, 130, 120);
        registrar.addActionListener(e -> registrar());
        JButton volver = boton("1.03", "Volver", false);
        volver.addActionListener(e -> ventana.menu());                                       // pasos 6-7
        add(aviso, BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(botonera(registrar, volver), BorderLayout.SOUTH);
    }

    /** Pasos 3 a 5. */
    boolean recargar() {
        List<OrdenInspeccion> l = conReintento("VEN-10-08", "MSG-10-23", ctrl::pendientes);
        if (l == null) {
            return false;
        }
        mostradas = l;
        List<Object[]> filas = new ArrayList<>();
        for (OrdenInspeccion o : l) {
            filas.add(new Object[] {o.numero(), o.parte().numero(), o.parte().entidad(), Formato.fecha(o.fechaOrden()),
                    o.estadoTexto()});
        }
        tabla.filas(filas);
        registrar.setEnabled(!l.isEmpty());                                                  // CA-01, estado 2
        mostrarAviso(aviso, l.isEmpty() ? Mensajes.texto("MSG-10-01") : null, false);
        return true;
    }

    /** Pasos 8 a 12. */
    private void registrar() {
        int f = tabla.getSelectedRow();
        if (f < 0) {
            mostrarAviso(aviso, Mensajes.texto("MSG-10-02"), true);                         // CA-01, estado 3
            return;
        }
        OrdenInspeccion o = mostradas.get(f);
        CtrlRegistrarActa.Apertura a = conReintento("VEN-10-08", "MSG-10-23", () -> ctrl.abrir(o));
        if (a == null) {
            return;
        }
        if (a.estadoActual() != null) {                                                      // paso 10, CA-10
            Dialogos.aceptar(this, "VEN-10-06", "MSG-10-22", "orden", o.numero(), "estado", a.estadoActual());
            recargar();
            return;
        }
        ventana.mostrar(new Pnt1002ActaInspeccion(ventana, ctrl, a, this));
    }

    @Override
    public String cus() {
        return "10";
    }

    @Override
    public String titulo() {
        return "Registrar acta de inspección — Inspecciones pendientes de acta";
    }

    @Override
    public JButton botonPorDefecto() {
        return registrar;
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-10-07", "MSG-10-24", "Ir a inicio de sesión"};
    }
}
