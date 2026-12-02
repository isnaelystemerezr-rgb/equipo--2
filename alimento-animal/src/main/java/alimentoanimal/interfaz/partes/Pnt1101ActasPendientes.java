package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlAjustarParte;
import alimentoanimal.entidad.Listas;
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

/** PNT-11-01 Actas pendientes de ajuste (CUS-11, pasos 1 a 16). */
public class Pnt1101ActasPendientes extends Pantalla {

    /** Pasos 1 a 5. */
    public static void abrir(VentanaPrincipal ventana, String opcion) {
        if (!CtrlAjustarParte.tienePermiso(opcion)) {                                        // CA-10
            Dialogos.aceptar(ventana, "VEN-11-08", "MSG-11-13");
            ventana.menu();
            return;
        }
        Pnt1101ActasPendientes p = new Pnt1101ActasPendientes(ventana, new CtrlAjustarParte());
        if (p.recargar()) {
            ventana.mostrar(p);
        } else {
            ventana.menu();
        }
    }

    private final CtrlAjustarParte ctrl;
    private final JLabel aviso = aviso("1.00");
    private final Tabla tabla = new Tabla("N.º de acta", "Parte", "Entidad", "Fecha del acta", "Firma");
    private final JButton ajustar = boton("1.02", "Ajustar parte", true);
    private List<OrdenInspeccion> mostradas = new ArrayList<>();

    private Pnt1101ActasPendientes(VentanaPrincipal ventana, CtrlAjustarParte ctrl) {
        super(ventana);
        this.ctrl = ctrl;
        tabla.setName("1.01");
        tabla.anchos(150, 150, 280, 120, 150);
        ajustar.addActionListener(e -> ajustar());
        JButton volver = boton("1.03", "Volver", false);
        volver.addActionListener(e -> ventana.menu());                                       // pasos 6-7
        add(aviso, BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(botonera(ajustar, volver), BorderLayout.SOUTH);
    }

    /** Pasos 3 a 5. */
    boolean recargar() {
        List<OrdenInspeccion> l = conReintento("VEN-11-07", "MSG-11-11", ctrl::pendientes);
        if (l == null) {
            return false;
        }
        mostradas = l;
        List<Object[]> filas = new ArrayList<>();
        for (OrdenInspeccion o : l) {
            filas.add(new Object[] {o.acta().numero(), o.parte().numero(), o.parte().entidad(), Formato.fecha(o.acta().fecha()),
                    o.acta().seNego() ? "Se negó" : Listas.texto(Listas.FIRMAS, o.acta().firma())});
        }
        tabla.filas(filas);
        ajustar.setEnabled(!l.isEmpty());                                                    // CA-01, estado 2
        mostrarAviso(aviso, l.isEmpty() ? Mensajes.texto("MSG-11-01") : null, false);
        return true;
    }

    /** Pasos 8 a 16. */
    private void ajustar() {
        int f = tabla.getSelectedRow();
        if (f < 0) {
            mostrarAviso(aviso, Mensajes.texto("MSG-11-02"), true);                         // CA-01, estado 3
            return;
        }
        OrdenInspeccion o = mostradas.get(f);
        CtrlAjustarParte.Apertura a = conReintento("VEN-11-07", "MSG-11-11", () -> ctrl.abrir(o));
        if (a == null) {
            return;
        }
        if (a.estadoActual() != null) {                                                      // paso 10, CA-02
            Dialogos.aceptar(this, "VEN-11-05", "MSG-11-03", "acta", o.acta().numero(), "estado", a.estadoActual());
            recargar();
            return;
        }
        ventana.mostrar(new Pnt1102AjustarParte(ventana, ctrl, a, this));
    }

    @Override
    public String cus() {
        return "11";
    }

    @Override
    public String titulo() {
        return "Ajustar parte según acta — Actas pendientes de ajuste";
    }

    @Override
    public JButton botonPorDefecto() {
        return ajustar;
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-11-06", "MSG-11-12", "Ir a inicio de sesión"};
    }
}
