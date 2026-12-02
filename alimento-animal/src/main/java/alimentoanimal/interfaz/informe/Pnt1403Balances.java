package alimentoanimal.interfaz.informe;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlElaborarInforme;
import alimentoanimal.entidad.Balance;
import alimentoanimal.entidad.Informe;
import alimentoanimal.interfaz.comun.Archivos;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Tabla;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;

/**
 * PNT-14-03 Balances técnicos (Tablas 1 a 5), CUS-14 pasos 31 a 38, con el resultado de CUS-13 (sus pantallas
 * PNT-13-01 y PNT-13-02 se muestran aquí: la tabla elegida en 3.01). En modo consulta (informe cerrado) muestra las
 * tablas guardadas y las descargas de DOC-14-01 y DOC-14-02.
 */
class Pnt1403Balances extends PasoInforme {

    /** Modo consulta de un informe que no es «Borrador» (paso 6). */
    static void consultar(VentanaPrincipal ventana, CtrlElaborarInforme ctrl, Informe i) {
        Pnt1403Balances p = new Pnt1403Balances(ventana, ctrl, null, i);
        if (p.tablas != null) ventana.mostrar(p);
    }

    private final Informe consulta;
    private List<Balance> tablas;
    private final JComboBox<String> elegida = new JComboBox<>();
    private final JTextField estado = new JTextField(30);
    private final JLabel error = aviso("3.02b");
    private final Tabla tabla = new Tabla("Indicador", "Promedio 5 años ant.", "Meta", "Diferencia", "% incremento");

    Pnt1403Balances(VentanaPrincipal ventana, CtrlElaborarInforme ctrl, CtrlElaborarInforme.Borrador b) {
        this(ventana, ctrl, b, null);
    }

    private Pnt1403Balances(VentanaPrincipal ventana, CtrlElaborarInforme ctrl, CtrlElaborarInforme.Borrador b, Informe consulta) {
        super(ventana, ctrl, b == null ? null : b);
        this.consulta = consulta;
        tablas = consulta == null ? b.resultado.tablas() : conReintento("VEN-14-09", "MSG-14-23", () -> ctrl.tablasGuardadas(consulta));
        if (tablas == null) return;
        Formulario form = new Formulario();
        tablas.forEach(t -> elegida.addItem(t.nombre()));
        elegida.addActionListener(e -> mostrar());
        form.agregar("3.01", "Tabla mostrada", elegida);
        estado.setEditable(false);
        JPanel pEstado = new JPanel();
        pEstado.setLayout(new BoxLayout(pEstado, BoxLayout.Y_AXIS));
        pEstado.add(estado);
        pEstado.add(error);
        form.agregar("3.02", "Estado del cálculo", estado, pEstado);
        tabla.anchos(260, 140, 140, 140, 100);
        DefaultTableCellRenderer derecha = new DefaultTableCellRenderer();
        derecha.setHorizontalAlignment(JLabel.RIGHT);
        for (int i = 1; i < 5; i++) tabla.getColumnModel().getColumn(i).setCellRenderer(derecha);
        JScrollPane s = new JScrollPane(tabla);
        s.setPreferredSize(new Dimension(800, 24 * 10 + 28));
        form.agregar("3.03", "Resultado de la tabla", tabla, s);

        JPanel avisos = new JPanel();
        avisos.setLayout(new BoxLayout(avisos, BoxLayout.Y_AXIS));
        if (consulta == null) {
            JLabel normas = aviso("3.00");
            mostrarAviso(normas, b.resultado.normas(), false);                                // MSG-14-12
            avisos.add(normas);
            for (String a : b.resultado.ajustes()) {                                            // MSG-13-05
                JLabel l = aviso("3.00b");
                mostrarAviso(l, a, false);
                avisos.add(l);
            }
            JButton recalcular = boton("3.04", "Recalcular", false);
            recalcular.addActionListener(e -> Pnt1402PartesCobertura.validarYCalcular(ventana, this, ctrl, b));
            JButton continuar = boton("3.05", "Continuar a metas", true);
            continuar.setEnabled(b.resultado.completo());                                       // paso 34
            continuar.addActionListener(e -> ventana.mostrar(new Pnt1404Metas(ventana, ctrl, b)));
            JButton atras = boton("3.06", "Atrás", false);
            atras.addActionListener(e -> ventana.mostrar(new Pnt1402PartesCobertura(ventana, ctrl, b, null)));
            add(botonera(recalcular, continuar, atras), BorderLayout.SOUTH);
            SwingUtilities.invokeLater(this::avisarErrores);
        } else {
            JLabel l = aviso("3.00");
            mostrarAviso(l, "Modo consulta: informe " + consulta.numero() + " · " + consulta.estado()
                    + " · elaborado el " + Formato.fecha(consulta.fechaElaboracion()), false);
            avisos.add(l);
            JButton docx = boton("3.07", "Descargar informe (DOCX)", false);
            docx.addActionListener(e -> descargar("DOC-14-01", "DOCX"));
            JButton pdf = boton("3.08", "Descargar informe (PDF)", false);
            pdf.addActionListener(e -> descargar("DOC-14-01", "PDF"));
            JButton xlsx = boton("3.09", "Descargar tablas (XLSX)", false);
            xlsx.addActionListener(e -> descargar("DOC-14-02", "XLSX"));
            JButton atras = boton("3.06", "Atrás", false);
            atras.addActionListener(e -> Pnt1401Informes.abrir(ventana, null));
            add(botonera(docx, pdf, xlsx, atras), BorderLayout.SOUTH);
        }
        add(avisos, BorderLayout.NORTH);
        add(arriba(form), BorderLayout.CENTER);
        mostrar();
    }

    /** Paso 26: VEN-14-06 con MSG-14-07 por cada tabla «Con errores». */
    private void avisarErrores() {
        for (Balance t : tablas) {
            if (t.estado().equals(Balance.CON_ERRORES)) {
                Dialogos.aceptar(this, "VEN-14-06", "MSG-14-07", "Tabla n", t.nombre(),
                        "motivo, p. ej. falta el rendimiento del cultivo «{cultivo}» en CUS-26", t.error());
            }
        }
    }

    private void mostrar() {
        Balance t = tablas.get(Math.max(elegida.getSelectedIndex(), 0));
        estado.setText(t.estado());
        mostrarAviso(error, t.error(), true);
        List<Object[]> filas = new ArrayList<>();
        for (Balance.Indicador x : t.indicadores()) {
            int d = x.columna().equals("plazas") ? 0 : 2;
            filas.add(new Object[] {x.nombre(), Formato.miles(x.base(), d), Formato.miles(x.meta(), d), Formato.miles(x.diferencia(), d),
                    x.pct() == null ? "—" : Formato.miles(x.pct(), 1) + " %"});
        }
        tabla.filas(filas);
    }

    private void descargar(String tipo, String formato) {
        Object[] doc = conReintento("VEN-14-09", "MSG-14-23", () -> ctrl.documento(tipo, consulta.numero(), formato));
        if (doc != null) Archivos.guardar(this, (String) doc[0], (byte[]) doc[1]);
    }

    @Override
    public boolean puedeSalir() {
        return consulta != null || super.puedeSalir();
    }

    @Override
    public String titulo() {
        Informe i = consulta != null ? consulta : b.informe;
        return "PNT-14-03 Balances técnicos · Informe " + i.periodo();
    }
}
