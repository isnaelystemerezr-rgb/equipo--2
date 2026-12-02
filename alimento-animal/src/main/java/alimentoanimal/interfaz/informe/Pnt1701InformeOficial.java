package alimentoanimal.interfaz.informe;

import alimentoanimal.app.Sesion;
import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlInformeOficial;
import alimentoanimal.entidad.Balance;
import alimentoanimal.entidad.Convocatoria;
import alimentoanimal.entidad.Informe;
import alimentoanimal.interfaz.comun.AreaTexto;
import alimentoanimal.interfaz.comun.Archivos;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.util.List;

/** PNT-17-01 Informe oficial (CUS-17). */
public class Pnt1701InformeOficial extends Pantalla {

    public static void abrir(VentanaPrincipal ventana, String opcion) {
        if (opcion != null && !CtrlInformeOficial.tienePermiso(opcion)) {
            Dialogos.aceptar(ventana, "VEN-17-06", "MSG-17-07");
            ventana.menu();
            return;
        }
        CtrlInformeOficial ctrl = new CtrlInformeOficial();
        List<Informe> l = ventana.actual().conReintento("VEN-17-05", "MSG-17-06", ctrl::avalados);
        if (l != null) ventana.mostrar(new Pnt1701InformeOficial(ventana, ctrl, l));
    }

    private final CtrlInformeOficial ctrl;
    private final List<Informe> avalados;
    private final JLabel aviso = aviso("17.00");
    private final JComboBox<String> informe = new JComboBox<>();
    private final AreaTexto resumen = new AreaTexto(null, 9, 5000);
    private final JButton generar = boton("17.03", "Generar informe oficial", true);
    private Convocatoria dictamen;

    private Pnt1701InformeOficial(VentanaPrincipal ventana, CtrlInformeOficial ctrl, List<Informe> avalados) {
        super(ventana);
        setLayout(new BorderLayout(0, 8));
        this.ctrl = ctrl;
        this.avalados = avalados;
        Formulario form = new Formulario();
        informe.addItem("");
        for (Informe i : avalados) informe.addItem(i.numero() + " – avalado " + i.periodo());
        informe.addActionListener(e -> alElegir());
        form.agregar("17.01", "Informe avalado", informe);
        resumen.setEditable(false);
        form.agregar("17.02", "Resumen", resumen, new JScrollPane(resumen));
        generar.setEnabled(false);
        generar.addActionListener(e -> generar());
        JButton volver = boton("17.04", "Volver", false);
        volver.addActionListener(e -> ventana.menu());
        add(aviso, BorderLayout.NORTH);
        add(arriba(form), BorderLayout.CENTER);
        add(botonera(generar, volver), BorderLayout.SOUTH);
        if (avalados.isEmpty()) mostrarAviso(aviso, Mensajes.texto("MSG-17-05"), false);       // CA-01
    }

    private Informe elegido() {
        int i = informe.getSelectedIndex();
        return i <= 0 ? null : avalados.get(i - 1);
    }

    /** Pasos 7 a 9. */
    private void alElegir() {
        mostrarAviso(aviso, null, false);
        Informe i = elegido();
        generar.setEnabled(false);
        resumen.setText("");
        if (i == null) return;
        dictamen = conReintento("VEN-17-05", "MSG-17-06", () -> ctrl.dictamen(i));
        List<Balance> tablas = conReintento("VEN-17-05", "MSG-17-06", () -> ctrl.tablas(i));
        if (tablas == null) return;
        StringBuilder b = new StringBuilder("Período de planificación: " + i.periodo() + "\n");
        b.append("Dictamen del CTA: ").append(dictamen == null ? "—" : dictamen.numeroDictamen() + " · " + dictamen.sentido()).append("\n");
        for (Balance t : tablas) b.append(t.nombre()).append(": ").append(t.estado()).append("\n");
        if (i.numeroOficial() != null) b.append("Informe oficial ya generado: ").append(i.numeroOficial()).append("\n");
        resumen.setText(b.toString());
        if (!CtrlInformeOficial.favorable(dictamen)) {                                          // CA-02
            mostrarAviso(aviso, Mensajes.texto("MSG-17-02"), true);
            return;
        }
        generar.setEnabled(true);
    }

    /** Pasos 11 a 26. */
    private void generar() {
        Informe i = elegido();
        if (i == null) {
            mostrarAviso(aviso, Mensajes.texto("MSG-17-01"), true);
            return;
        }
        List<String> dif = conReintento("VEN-17-05", "MSG-17-06", () -> ctrl.diferencias(i));      // VR-02
        if (dif == null) return;
        if (!dif.isEmpty()) {
            Dialogos.aceptar(this, "VEN-17-03", "MSG-17-03", "lista", String.join("; ", dif));
            return;
        }
        if (i.numeroOficial() != null && Dialogos.ven(this, "VEN-17-04", "MSG-17-08", new String[] {"Regenerar", "Cancelar"},
                "número", i.numero(), "IOF", i.numeroOficial()) != 0) {                         // CA-04
            return;
        }
        CtrlInformeOficial.Generado g = conReintento("VEN-17-05", "MSG-17-06", () -> ctrl.generar(i, Sesion.usuario()));
        if (g == null) return;
        if (g.error() != null) {
            Dialogos.aceptar(this, "VEN-17-02", "MSG-17-02");
            return;
        }
        if (Dialogos.ven(this, "VEN-17-01", "MSG-17-04", new String[] {"Descargar informe", "Aceptar"}, "número", g.numero()) == 0) {
            Archivos.guardar(this, g.archivo(), g.pdf());
        }
        abrir(ventana, null);
    }

    @Override
    public String cus() {
        return "17";
    }

    @Override
    public String titulo() {
        return "PNT-17-01 Informe oficial";
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-17-06", "MSG-17-07", "Ir a inicio de sesión"};
    }
}
