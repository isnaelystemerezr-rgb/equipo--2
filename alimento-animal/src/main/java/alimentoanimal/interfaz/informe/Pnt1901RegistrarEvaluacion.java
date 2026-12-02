package alimentoanimal.interfaz.informe;

import alimentoanimal.app.Sesion;
import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlRegistrarEvaluacion;
import alimentoanimal.control.CtrlRegistrarRemision;
import alimentoanimal.entidad.Informe;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.Remision;
import alimentoanimal.entidad.TipoDocumento;
import alimentoanimal.interfaz.comun.AreaTexto;
import alimentoanimal.interfaz.comun.Archivos;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.PanelDesplazable;
import alimentoanimal.interfaz.comun.Pantalla;
import alimentoanimal.interfaz.partes.PanelAdjuntos;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** PNT-19-01 Registrar evaluación de organismo superior (CUS-19). */
public class Pnt1901RegistrarEvaluacion extends Pantalla {

    public static void abrir(VentanaPrincipal ventana, String opcion) {
        if (opcion != null && !CtrlRegistrarEvaluacion.tienePermiso(opcion)) {
            Dialogos.aceptar(ventana, "VEN-19-09", "MSG-19-18");
            ventana.menu();
            return;
        }
        CtrlRegistrarEvaluacion ctrl = new CtrlRegistrarEvaluacion();
        List<Informe> l = ventana.actual().conReintento("VEN-19-08", "MSG-19-17", ctrl::informes);
        if (l != null) ventana.mostrar(new Pnt1901RegistrarEvaluacion(ventana, ctrl, l));
    }

    private final CtrlRegistrarEvaluacion ctrl;
    private final List<Informe> informes;
    private List<Remision> pendientes = new ArrayList<>();
    private final Formulario form = new Formulario();
    private final JLabel aviso = aviso("19.00");
    private final JComboBox<String> informe = new JComboBox<>(), organismo = new JComboBox<>(), resultado = new JComboBox<>();
    private final CampoTexto fecha = new CampoTexto("dd/mm/aaaa", 10), documento = CampoTexto.conCaracteres(null, 30, "[A-Za-z0-9/-]");
    private final AreaTexto observaciones = new AreaTexto(null, 5, 12000);
    private final PanelAdjuntos archivos;

    private Pnt1901RegistrarEvaluacion(VentanaPrincipal ventana, CtrlRegistrarEvaluacion ctrl, List<Informe> informes) {
        super(ventana);
        setLayout(new BorderLayout(0, 8));
        this.ctrl = ctrl;
        this.informes = informes;
        informe.addItem("");
        informes.forEach(i -> informe.addItem(i.numeroOficial()));
        informe.addActionListener(e -> alElegirInforme());
        form.agregar("19.01", "Informe remitido", informe);
        organismo.addActionListener(e -> form.limpiar("19.02"));
        form.agregar("19.02", "Organismo evaluador", organismo);
        fecha.setColumns(10);
        JPanel pFecha = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pFecha.add(fecha);
        fecha.getDocument().addDocumentListener(PasoInforme.alEscribir(() -> form.limpiar("19.03")));
        fecha.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                if (remision() != null && CtrlRegistrarEvaluacion.fecha(fecha.getText(), remision()) == null) {
                    form.marcar("19.03", Mensajes.texto("MSG-19-03"));
                }
            }
        });
        form.agregar("19.03", "Fecha de evaluación", fecha, pFecha);
        documento.setColumns(20);
        JPanel pDoc = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pDoc.add(documento);
        documento.getDocument().addDocumentListener(PasoInforme.alEscribir(() -> form.limpiar("19.04")));
        form.agregar("19.04", "N.º del documento", documento, pDoc);
        resultado.addItem("");
        Listas.RESULTADOS_EVALUACION.forEach(resultado::addItem);
        resultado.addActionListener(e -> form.limpiar("19.05"));
        form.agregar("19.05", "Resultado", resultado);
        JPanel pObs = new JPanel(new BorderLayout());
        pObs.add(new JScrollPane(observaciones), BorderLayout.CENTER);
        pObs.add(PasoInforme.contadorPalabras(observaciones, CtrlRegistrarEvaluacion.OBSERVACIONES, () -> form.limpiar("19.06")),
                BorderLayout.SOUTH);
        form.agregar("19.06", "Observaciones", observaciones, pObs);
        archivos = new PanelAdjuntos(ctrl::revisarArchivo, new TipoDocumento[] {TipoDocumento.DOC_EVALUACION}, "VEN-19-06", null, 5, true,
                "PDF, JPG o PNG, hasta 10 MB; de 1 a 5 archivos.");
        archivos.alCambiar(() -> form.limpiar("19.07"));
        form.agregar("19.07", "Documento de evaluación", archivos, archivos);
        JButton registrar = boton("19.08", "Registrar evaluación", true);
        registrar.addActionListener(e -> registrar());
        JButton cancelar = boton("19.09", "Cancelar", false);
        cancelar.addActionListener(e -> {
            if (puedeSalir()) ventana.menu();
        });
        JScrollPane scroll = new JScrollPane(new PanelDesplazable(form));
        scroll.setBorder(BorderFactory.createEmptyBorder());
        add(aviso, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(botonera(registrar, cancelar), BorderLayout.SOUTH);
        if (informes.isEmpty()) {                                                              // CA-01
            mostrarAviso(aviso, Mensajes.texto("MSG-19-16"), false);
            registrar.setEnabled(false);
        }
    }

    /** 19.02: los destinatarios del informe que aún no lo evaluaron. */
    private void alElegirInforme() {
        form.limpiar("19.01");
        organismo.removeAllItems();
        organismo.addItem("");
        int i = informe.getSelectedIndex();
        if (i <= 0) return;
        List<Remision> l = conReintento("VEN-19-08", "MSG-19-17", () -> ctrl.pendientes(informes.get(i - 1)));
        pendientes = l == null ? new ArrayList<>() : l;
        for (Remision r : pendientes) organismo.addItem(CtrlRegistrarRemision.destinatario(r.organismo(), r.nombreOtro()));
    }

    private Remision remision() {
        int i = organismo.getSelectedIndex();
        return i <= 0 || i > pendientes.size() ? null : pendientes.get(i - 1);
    }

    /** Pasos 18 a 33. */
    private void registrar() {
        boolean hay = false;
        if (informe.getSelectedIndex() <= 0) { form.marcar("19.01", Mensajes.texto("MSG-19-01")); hay = true; }
        Remision r = remision();
        if (r == null) { form.marcar("19.02", Mensajes.texto("MSG-19-02")); hay = true; }
        LocalDate f = r == null ? null : CtrlRegistrarEvaluacion.fecha(fecha.getText(), r);
        if (f == null) { form.marcar("19.03", Mensajes.texto("MSG-19-03")); hay = true; }
        String doc = Formato.texto(documento.getText());
        if (!doc.isEmpty() && !doc.matches(CtrlRegistrarRemision.PATRON_OFICIO)) { form.marcar("19.04", Mensajes.texto("MSG-19-09")); hay = true; }
        String res = (String) resultado.getSelectedItem();
        if (res == null || res.isEmpty()) { form.marcar("19.05", Mensajes.texto("MSG-19-04")); hay = true; }
        int n = PasoInforme.palabrasDe(observaciones);
        if (n == 0 && res != null && !res.isEmpty() && !res.equals("Aprobado")) {
            form.marcar("19.06", Mensajes.texto("MSG-19-06"));
            hay = true;
        } else if (n > 0 && (n < 20 || n > 800)) {
            form.marcar("19.06", Mensajes.texto("MSG-19-05"));
            hay = true;
        }
        if (archivos.adjuntos().isEmpty()) { form.marcar("19.07", Mensajes.texto("MSG-19-07")); hay = true; }
        if (hay) return;
        String org = (String) organismo.getSelectedItem();
        if (Dialogos.ven(this, "VEN-19-01", "MSG-19-14", new String[] {"Registrar", "Volver"}, "resultado", res, "organismo", org) != 0) return;
        CtrlRegistrarEvaluacion.Registrada g = conReintento("VEN-19-08", "MSG-19-17", () -> ctrl.registrar(r, f, doc, res,
                observaciones.getText(), archivos.adjuntos(), Sesion.usuario()));
        if (g == null) return;
        if (g.yaEvaluada()) {                                                                  // VR-05
            Dialogos.aceptar(this, "VEN-19-05", "MSG-19-10", "organismo", org, "número", r.informeOficial());
            return;
        }
        if (Dialogos.ven(this, "VEN-19-02", "MSG-19-11", new String[] {"Descargar constancia", "Aceptar"}, "resultado", res) == 0) {
            Archivos.guardar(this, g.archivo(), g.pdf());
        }
        if ("Aprobado".equals(g.estadoInforme())) Dialogos.aceptar(this, "VEN-19-03", "MSG-19-12", "número", r.informeOficial());
        else if (!res.equals("Aprobado")) Dialogos.aceptar(this, "VEN-19-04", "MSG-19-13");    // CA-05
        ventana.menu();
    }

    @Override
    public boolean puedeSalir() {
        boolean escrito = informe.getSelectedIndex() > 0 || !Formato.texto(fecha.getText()).isEmpty() || resultado.getSelectedIndex() > 0
                || !Formato.texto(observaciones.getText()).isEmpty() || !archivos.adjuntos().isEmpty();
        return !escrito || Dialogos.ven(this, "VEN-19-07", "MSG-19-15", new String[] {"Descartar", "Seguir"}) == 0;
    }

    @Override
    public String cus() {
        return "19";
    }

    @Override
    public String titulo() {
        return "PNT-19-01 Registrar evaluación de organismo superior";
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-19-09", "MSG-19-18", "Ir a inicio de sesión"};
    }
}
