package alimentoanimal.interfaz.informe;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlElaborarInforme;
import alimentoanimal.interfaz.comun.AreaTexto;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.PanelDesplazable;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;

/** PNT-14-05 Texto del informe (CUS-14, pasos 49 a 57). */
class Pnt1405Texto extends PasoInforme {

    private final Formulario form = new Formulario();
    private final AreaTexto intro = new AreaTexto(null, 5, 12000), analisis = new AreaTexto(null, 7, 20000),
            conclusiones = new AreaTexto(null, 5, 12000), omisiones = new AreaTexto(null, 3, 6000);
    private final CampoTexto fecha = new CampoTexto("dd/mm/aaaa", 10);

    Pnt1405Texto(VentanaPrincipal ventana, CtrlElaborarInforme ctrl, CtrlElaborarInforme.Borrador b) {
        super(ventana, ctrl, b);
        seccion("5.01", "Introducción", intro, b.introduccion, CtrlElaborarInforme.INTRODUCCION);
        seccion("5.02", "Análisis de los balances", analisis, b.analisis, CtrlElaborarInforme.ANALISIS);
        seccion("5.03", "Conclusiones y recomendaciones", conclusiones, b.conclusiones, CtrlElaborarInforme.CONCLUSIONES);
        seccion("5.04", "Omisiones de cobertura", omisiones, b.omisiones, CtrlElaborarInforme.OMISIONES);
        form.visible("5.04", !b.cobertura.isEmpty());                                         // obligatorio si 2.02 tenía filas
        fecha.setColumns(10);
        fecha.setText(Formato.fecha(b.fecha != null ? b.fecha : LocalDate.now()));
        fecha.getDocument().addDocumentListener(alEscribir(() -> {
            form.limpiar("5.05");
            b.cambios = true;
        }));
        JPanel pFecha = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pFecha.add(fecha);
        form.agregar("5.05", "Fecha de elaboración", fecha, pFecha);

        JButton continuar = boton("5.06", "Continuar a resumen", true);
        continuar.addActionListener(e -> continuar());
        JButton guardar = boton("5.07", "Guardar borrador", false);
        guardar.addActionListener(e -> guardar(true));
        JButton atras = boton("5.08", "Atrás", false);
        atras.addActionListener(e -> {
            tomarDatos();
            ventana.mostrar(new Pnt1404Metas(ventana, ctrl, b));
        });
        JScrollPane scroll = new JScrollPane(new PanelDesplazable(form));
        scroll.setBorder(BorderFactory.createEmptyBorder());
        add(scroll, BorderLayout.CENTER);
        add(botonera(continuar, guardar, atras), BorderLayout.SOUTH);
    }

    private void seccion(String id, String nombre, AreaTexto area, String valor, int[] rango) {
        area.setText(valor == null ? "" : valor);
        JPanel p = new JPanel(new BorderLayout());
        p.add(new JScrollPane(area), BorderLayout.CENTER);
        p.add(contadorPalabras(area, rango, () -> {
            form.limpiar(id);
            b.cambios = true;
        }), BorderLayout.SOUTH);
        form.agregar(id, nombre, area, p);
    }

    @Override
    protected void tomarDatos() {
        b.introduccion = valor(intro);
        b.analisis = valor(analisis);
        b.conclusiones = valor(conclusiones);
        b.omisiones = valor(omisiones);
        LocalDate f = CtrlElaborarInforme.fecha(fecha.getText());
        if (f != null) b.fecha = f;
    }

    private static String valor(AreaTexto a) {
        return Formato.texto(a.getText()).isEmpty() ? null : a.getText().trim();
    }

    /** Pasos 50 a 54: valida cada sección y la fecha; todas las faltas a la vez. */
    private void continuar() {
        tomarDatos();
        String[] errores = {
                CtrlElaborarInforme.errorSeccion("Introducción", b.introduccion, CtrlElaborarInforme.INTRODUCCION, true),
                CtrlElaborarInforme.errorSeccion("Análisis de los balances", b.analisis, CtrlElaborarInforme.ANALISIS, true),
                CtrlElaborarInforme.errorSeccion("Conclusiones y recomendaciones", b.conclusiones, CtrlElaborarInforme.CONCLUSIONES, true),
                CtrlElaborarInforme.errorSeccion("Omisiones de cobertura", b.omisiones, CtrlElaborarInforme.OMISIONES, !b.cobertura.isEmpty())};
        String[] ids = {"5.01", "5.02", "5.03", "5.04"};
        boolean hay = false;
        for (int i = 0; i < ids.length; i++) {
            if (errores[i] != null) {
                form.marcar(ids[i], errores[i]);
                hay = true;
            }
        }
        if (CtrlElaborarInforme.fecha(fecha.getText()) == null) {
            form.marcar("5.05", Mensajes.texto("MSG-14-16"));
            hay = true;
        }
        if (!hay) ventana.mostrar(new Pnt1406Resumen(ventana, ctrl, b));
    }

    @Override
    public String titulo() {
        return "PNT-14-05 Texto del informe · Informe " + b.informe.periodo();
    }
}
