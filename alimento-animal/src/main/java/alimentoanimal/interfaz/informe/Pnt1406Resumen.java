package alimentoanimal.interfaz.informe;

import alimentoanimal.app.Sesion;
import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlElaborarInforme;
import alimentoanimal.interfaz.comun.Archivos;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

/** PNT-14-06 Resumen y generación (CUS-14, pasos 58 a 72). */
class Pnt1406Resumen extends PasoInforme {

    private final JLabel aviso = aviso("6.00");

    Pnt1406Resumen(VentanaPrincipal ventana, CtrlElaborarInforme ctrl, CtrlElaborarInforme.Borrador b) {
        super(ventana, ctrl, b);
        Formulario form = new Formulario();
        boolean[] puntos = CtrlElaborarInforme.verificacion(b);
        JPanel lista = new JPanel();
        lista.setLayout(new BoxLayout(lista, BoxLayout.Y_AXIS));
        List<String> pendientes = new ArrayList<>();
        for (int i = 0; i < puntos.length; i++) {
            JLabel l = new JLabel((puntos[i] ? "✔  " : "✘  ") + CtrlElaborarInforme.PUNTOS[i]);
            l.setForeground(puntos[i] ? new java.awt.Color(0x2E, 0x7D, 0x32) : Formulario.ROJO);
            lista.add(l);
            if (!puntos[i]) pendientes.add(CtrlElaborarInforme.PUNTOS[i].toLowerCase());
        }
        form.agregar("6.01", "Lista de verificación previa", lista);
        JButton generar = boton("6.02", "Generar informe y cerrar", true);
        generar.setEnabled(pendientes.isEmpty());
        generar.addActionListener(e -> generar());
        if (!pendientes.isEmpty()) {
            mostrarAviso(aviso, Mensajes.texto("MSG-14-17", "lista de pendientes: tablas sin calcular, secciones incompletas",
                    String.join(", ", pendientes)), true);
        }
        JButton guardar = boton("6.03", "Guardar borrador", false);
        guardar.addActionListener(e -> guardar(true));
        JButton atras = boton("6.04", "Atrás", false);
        atras.addActionListener(e -> ventana.mostrar(new Pnt1405Texto(ventana, ctrl, b)));
        add(aviso, BorderLayout.NORTH);
        add(arriba(form), BorderLayout.CENTER);
        add(botonera(generar, guardar, atras), BorderLayout.SOUTH);
    }

    /** Pasos 61 a 72. */
    private void generar() {
        if (Dialogos.ven(this, "VEN-14-01", "MSG-14-18", new String[] {"Sí, generar", "No"},
                "a", b.informe.anioInicio(), "b", b.informe.anioMeta()) != 0) {
            return;
        }
        CtrlElaborarInforme.Generado g = conReintento("VEN-14-09", "MSG-14-23", () -> ctrl.generar(b, Sesion.usuario()));
        if (g == null) return;
        if (g.discrepancias() != null) {                                                       // paso 62: CUS-12 no se supera
            Dialogos.texto(this, "VEN-12-01", "Error", g.discrepancias(), new String[] {"Aceptar"});
            return;
        }
        if (g.cerradoPorOtro()) {                                                              // CA-11
            Dialogos.aceptar(this, "VEN-14-07", "MSG-14-26");
            Pnt1403Balances.consultar(ventana, ctrl, b.informe);
            return;
        }
        String[] botones = {"Descargar informe (DOCX)", "Descargar informe (PDF)", "Descargar tablas (XLSX)", "Aceptar"};
        while (true) {
            int r = Dialogos.ven(this, "VEN-14-02", "MSG-14-19", botones, "número", g.numero(),
                    "nombre del documento", g.nombreDocx(), "nombre de la hoja", g.nombreXlsx());
            if (r == 0) Archivos.guardar(this, g.nombreDocx(), g.docx());
            else if (r == 1) Archivos.guardar(this, g.nombrePdf(), g.pdf());
            else if (r == 2) Archivos.guardar(this, g.nombreXlsx(), g.xlsx());
            else break;
        }
        Pnt1401Informes.abrir(ventana, null);
    }

    @Override
    public String titulo() {
        return "PNT-14-06 Resumen y generación · Informe " + b.informe.periodo();
    }
}
