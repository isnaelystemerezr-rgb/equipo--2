package alimentoanimal.interfaz.informe;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlConvertirBalances;
import alimentoanimal.control.CtrlElaborarInforme;
import alimentoanimal.interfaz.comun.AreaTexto;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Tabla;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** PNT-14-04 Metas y brechas (CUS-14, pasos 39 a 48). */
class Pnt1404Metas extends PasoInforme {

    private final Formulario form = new Formulario();
    private final JLabel aviso = aviso("4.00");
    private final CampoTexto normaVac = CampoTexto.numero(10, true), normaMen = CampoTexto.numero(10, true),
            ugmVac = CampoTexto.numero(13, true), ugmMen = CampoTexto.numero(13, true);
    private final Tabla brechas = new Tabla("Categoría", "Alimento (tn)", "Hectáreas", "Valor (MM CUP)");
    private final AreaTexto justificacion = new AreaTexto(null, 5, 6000);

    Pnt1404Metas(VentanaPrincipal ventana, CtrlElaborarInforme ctrl, CtrlElaborarInforme.Borrador b) {
        super(ventana, ctrl, b);
        campo("4.01", "Norma kg/UGM/día " + b.informe.anioMeta() + " – vacuno", normaVac, b.normaVacuno, true);
        campo("4.02", "Norma kg/UGM/día " + b.informe.anioMeta() + " – ganado menor", normaMen, b.normaMenor, true);
        JPanel ugm = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        ugmVac.setColumns(12);
        ugmMen.setColumns(12);
        ugmVac.setText(texto(b.ugmVacuno));
        ugmMen.setText(texto(b.ugmMenor));
        ugm.add(new JLabel("Vacuno"));
        ugm.add(ugmVac);
        ugm.add(new JLabel("Ganado menor"));
        ugm.add(ugmMen);
        alSalir(ugmVac, "4.03", false);
        alSalir(ugmMen, "4.03", false);
        form.agregar("4.03", "UGM proyectadas " + b.informe.anioMeta(), ugmVac, ugm);
        brechas.anchos(240, 150, 150, 150);
        JScrollPane s = new JScrollPane(brechas);
        s.setPreferredSize(new Dimension(700, 24 * 4 + 28));
        form.agregar("4.04", "Brechas (Meta − Promedio)", brechas, s);
        justificacion.setText(b.justificacion == null ? "" : b.justificacion);
        JPanel pJust = new JPanel(new BorderLayout());
        pJust.add(new JScrollPane(justificacion), BorderLayout.CENTER);
        pJust.add(contadorPalabras(justificacion, CtrlElaborarInforme.JUSTIFICACION, () -> {
            form.limpiar("4.05");
            b.cambios = true;
        }), BorderLayout.SOUTH);
        form.agregar("4.05", "Justificación de metas menores al promedio", justificacion, pJust);

        JButton continuar = boton("4.06", "Recalcular y continuar", true);
        continuar.addActionListener(e -> continuar());
        JButton atras = boton("4.07", "Atrás", false);
        atras.addActionListener(e -> {
            tomarDatos();
            ventana.mostrar(new Pnt1403Balances(ventana, ctrl, b));
        });
        add(aviso, BorderLayout.NORTH);
        add(new JScrollPane(arriba(form)), BorderLayout.CENTER);
        add(botonera(continuar, atras), BorderLayout.SOUTH);
        mostrarBrechas(b.resultado);
    }

    private static String texto(BigDecimal v) {
        return v == null ? "" : Formato.decimal(v, 2);
    }

    private void campo(String id, String etiqueta, CampoTexto c, BigDecimal valor, boolean norma) {
        c.setColumns(8);
        c.setText(texto(valor));
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        p.add(c);
        alSalir(c, id, norma);
        form.agregar(id, etiqueta, c, p);
    }

    /** Pasos 40-41: valida al salir del campo; un cambio invalida las tablas de la categoría (se recalcula en 4.06). */
    private void alSalir(CampoTexto c, String id, boolean norma) {
        c.getDocument().addDocumentListener(alEscribir(() -> {
            form.limpiar(id);
            b.cambios = true;
        }));
        c.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                String error = CtrlElaborarInforme.errorNumero(c.getText(), norma);
                if (error != null) form.marcar(id, error);
            }
        });
    }

    private void mostrarBrechas(CtrlConvertirBalances.Resultado r) {
        List<Object[]> filas = new ArrayList<>();
        for (String[] f : CtrlElaborarInforme.brechas(r)) filas.add(f);
        brechas.filas(filas);
        List<String> menores = CtrlElaborarInforme.metasMenores(r, b.informe.anioMeta());
        form.visible("4.05", !menores.isEmpty() || !Formato.texto(justificacion.getText()).isEmpty());   // condicional
        mostrarAviso(aviso, menores.isEmpty() ? null : String.join(" ", menores), true);
        revalidate();
    }

    @Override
    protected void tomarDatos() {
        if (CtrlElaborarInforme.errorNumero(normaVac.getText(), true) == null) b.normaVacuno = CtrlElaborarInforme.numero(normaVac.getText());
        if (CtrlElaborarInforme.errorNumero(normaMen.getText(), true) == null) b.normaMenor = CtrlElaborarInforme.numero(normaMen.getText());
        if (CtrlElaborarInforme.errorNumero(ugmVac.getText(), false) == null) b.ugmVacuno = CtrlElaborarInforme.numero(ugmVac.getText());
        if (CtrlElaborarInforme.errorNumero(ugmMen.getText(), false) == null) b.ugmMenor = CtrlElaborarInforme.numero(ugmMen.getText());
        b.justificacion = Formato.texto(justificacion.getText()).isEmpty() ? null : justificacion.getText().trim();
    }

    /** Pasos 42 a 48: valida, recalcula CUS-13 con las metas y pasa a PNT-14-05. */
    private void continuar() {
        boolean hay = false;
        String[][] campos = {{"4.01", normaVac.getText(), "n"}, {"4.02", normaMen.getText(), "n"},
                {"4.03", ugmVac.getText(), "u"}, {"4.03", ugmMen.getText(), "u"}};
        for (String[] c : campos) {
            String error = CtrlElaborarInforme.errorNumero(c[1], c[2].equals("n"));
            if (error != null && !form.tieneError(c[0])) {
                form.marcar(c[0], error);
                hay = true;
            } else if (error != null) {
                hay = true;
            }
        }
        if (hay) return;
        tomarDatos();
        CtrlConvertirBalances.Resultado r = conReintento("VEN-14-09", "MSG-14-23", () -> ctrl.calcular(b));
        if (r == null) return;
        mostrarBrechas(r);
        if (!CtrlElaborarInforme.metasMenores(r, b.informe.anioMeta()).isEmpty()) {
            String error = CtrlElaborarInforme.errorSeccion("Justificación de metas", b.justificacion, CtrlElaborarInforme.JUSTIFICACION, true);
            if (error != null) {
                form.marcar("4.05", error);
                return;
            }
        }
        ventana.mostrar(new Pnt1405Texto(ventana, ctrl, b));
    }

    @Override
    public String titulo() {
        return "PNT-14-04 Metas y brechas · Informe " + b.informe.periodo();
    }
}
