package alimentoanimal.interfaz.informe;

import alimentoanimal.app.Sesion;
import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlRegistrarDictamen;
import alimentoanimal.entidad.Convocatoria;
import alimentoanimal.entidad.Listas;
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
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.time.LocalDate;
import java.util.List;

/** PNT-16-01 Registrar dictamen del CTA (CUS-16). */
public class Pnt1601RegistrarDictamen extends Pantalla {

    public static void abrir(VentanaPrincipal ventana, String opcion) {
        if (!CtrlRegistrarDictamen.tienePermiso(opcion)) {
            Dialogos.aceptar(ventana, "VEN-16-07", "MSG-16-19");
            ventana.menu();
            return;
        }
        CtrlRegistrarDictamen ctrl = new CtrlRegistrarDictamen();
        List<Convocatoria> vigentes = ventana.actual().conReintento("VEN-16-06", "MSG-16-18", ctrl::vigentes);
        if (vigentes != null) ventana.mostrar(new Pnt1601RegistrarDictamen(ventana, ctrl, vigentes));
    }

    private final CtrlRegistrarDictamen ctrl;
    private final List<Convocatoria> vigentes;
    private final Formulario form = new Formulario();
    private final JLabel aviso = aviso("16.00"), plazo = aviso("16.00b");
    private final JComboBox<String> convocatoria = new JComboBox<>();
    private final CampoTexto fecha = new CampoTexto("dd/mm/aaaa", 10);
    final TablaPersonas asistentes = new TablaPersonas(true, "Agregar asistente", this::alCambiarAsistentes);
    private final JComboBox<String> sentido = new JComboBox<>();
    private final AreaTexto fundamentacion = new AreaTexto(null, 6, 12000), observaciones = new AreaTexto(null, 4, 8000),
            justificacion = new AreaTexto(null, 3, 300);
    private final PanelAdjuntos acta;
    private final JCheckBox firmada = new JCheckBox("El acta está firmada por los asistentes");
    private boolean fuera;

    Pnt1601RegistrarDictamen(VentanaPrincipal ventana, CtrlRegistrarDictamen ctrl, List<Convocatoria> vigentes) {
        super(ventana);
        setLayout(new BorderLayout(0, 8));
        this.ctrl = ctrl;
        this.vigentes = vigentes;
        convocatoria.addItem("");
        vigentes.forEach(c -> convocatoria.addItem(c.numero() + " – " + Formato.fechaHora(c.fechaHora())));
        convocatoria.addActionListener(e -> {
            form.limpiar("16.01");
            calcularPlazo();
        });
        form.agregar("16.01", "Convocatoria", convocatoria);
        fecha.setColumns(10);
        JPanel pFecha = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pFecha.add(fecha);
        fecha.getDocument().addDocumentListener(PasoInforme.alEscribir(() -> form.limpiar("16.02")));
        fecha.addFocusListener(new FocusAdapter() {                                           // pasos 7-8
            @Override
            public void focusLost(FocusEvent e) {
                if (elegida() != null && CtrlRegistrarDictamen.fecha(fecha.getText(), elegida()) == null) {
                    form.marcar("16.02", Mensajes.texto("MSG-16-02"));
                }
                calcularPlazo();
            }
        });
        form.agregar("16.02", "Fecha de la sesión realizada", fecha, pFecha);
        form.agregar("16.03", "Asistentes", asistentes.tabla(), asistentes);
        sentido.addItem("");
        Listas.SENTIDOS.forEach(sentido::addItem);
        sentido.addActionListener(e -> form.limpiar("16.04"));
        form.agregar("16.04", "Sentido del dictamen", sentido);
        area("16.05", "Fundamentación", fundamentacion, new int[] {50, 1000});
        area("16.06", "Observaciones", observaciones, new int[] {20, 2000});
        justificacion.getDocument().addDocumentListener(PasoInforme.alEscribir(() -> form.limpiar("16.07")));
        form.agregar("16.07", "Justificación del retraso", justificacion, justificacion.conContador());
        form.visible("16.07", false);
        acta = new PanelAdjuntos(ctrl::revisarArchivo, new TipoDocumento[] {TipoDocumento.ACTA_CTA}, "VEN-16-05", null,
                CtrlRegistrarDictamen.MAX_ARCHIVOS, true, "PDF, JPG o PNG, hasta 10 MB; de 1 a 5 archivos.");
        acta.alCambiar(() -> form.limpiar("16.08"));
        form.agregar("16.08", "Acta firmada", acta, acta);
        firmada.addActionListener(e -> form.limpiar("16.09"));
        form.agregar("16.09", "Confirmación", firmada);
        JButton registrar = boton("16.10", "Registrar dictamen", true);
        registrar.addActionListener(e -> registrar());
        JButton cancelar = boton("16.11", "Cancelar", false);
        cancelar.addActionListener(e -> {
            if (puedeSalir()) ventana.menu();
        });
        JPanel avisos = new JPanel();
        avisos.setLayout(new javax.swing.BoxLayout(avisos, javax.swing.BoxLayout.Y_AXIS));
        avisos.add(aviso);
        avisos.add(plazo);
        JScrollPane scroll = new JScrollPane(new PanelDesplazable(form));
        scroll.setBorder(BorderFactory.createEmptyBorder());
        add(avisos, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(botonera(registrar, cancelar), BorderLayout.SOUTH);
        if (vigentes.isEmpty()) {                                                              // CA-01
            mostrarAviso(aviso, Mensajes.texto("MSG-16-17"), true);
            registrar.setEnabled(false);
        }
    }

    private void area(String id, String nombre, AreaTexto a, int[] rango) {
        JPanel p = new JPanel(new BorderLayout());
        p.add(new JScrollPane(a), BorderLayout.CENTER);
        p.add(PasoInforme.contadorPalabras(a, rango, () -> form.limpiar(id)), BorderLayout.SOUTH);
        form.agregar(id, nombre, a, p);
    }

    private Convocatoria elegida() {
        int i = convocatoria.getSelectedIndex();
        return i <= 0 ? null : vigentes.get(i - 1);
    }

    /** Paso 8 (VR-02, CA-03): más de 48 h desde la sesión → FUERA DE PLAZO y 16.07 obligatorio. */
    private void calcularPlazo() {
        Convocatoria c = elegida();
        LocalDate f = c == null ? null : CtrlRegistrarDictamen.fecha(fecha.getText(), c);
        fuera = f != null && ctrl.fueraDePlazo(f, c);
        form.visible("16.07", fuera);
        mostrarAviso(plazo, fuera ? Mensajes.texto("MSG-16-12") : null, true);
        revalidate();
    }

    /** Paso 11: recalcula el quórum tras cada cambio. */
    private void alCambiarAsistentes() {
        form.limpiar("16.03");
    }

    /** Pasos 22 a 39. */
    private void registrar() {
        boolean hay = false;
        Convocatoria c = elegida();
        if (c == null) { form.marcar("16.01", Mensajes.texto("MSG-16-01")); hay = true; }
        LocalDate f = c == null ? null : CtrlRegistrarDictamen.fecha(fecha.getText(), c);
        if (c != null && f == null) { form.marcar("16.02", Mensajes.texto("MSG-16-02")); hay = true; }
        List<Convocatoria.Participante> lista = asistentes.filas();
        String quorum = CtrlRegistrarDictamen.errorAsistentes(lista);
        if (quorum != null) { form.marcar("16.03", quorum); hay = true; }
        String s = (String) sentido.getSelectedItem();
        if (s == null || s.isEmpty()) { form.marcar("16.04", Mensajes.texto("MSG-16-05")); hay = true; }
        int nf = PasoInforme.palabrasDe(fundamentacion);
        if (nf < 50 || nf > 1000) { form.marcar("16.05", Mensajes.texto("MSG-16-06")); hay = true; }
        if (s != null && !s.isEmpty() && !s.equals("Favorable") && PasoInforme.palabrasDe(observaciones) < 20) {
            form.marcar("16.06", Mensajes.texto("MSG-16-07"));
            hay = true;
        }
        int nj = Formato.texto(justificacion.getText()).length();
        if (fuera && (nj < 20 || nj > 300)) { form.marcar("16.07", Mensajes.texto("MSG-16-11")); hay = true; }
        if (acta.adjuntos().isEmpty()) { form.marcar("16.08", Mensajes.texto("MSG-16-08")); hay = true; }
        if (!firmada.isSelected()) { form.marcar("16.09", Mensajes.texto("MSG-16-10")); hay = true; }
        mostrarAviso(aviso, hay ? "Corrija los campos marcados" : null, true);
        if (hay) return;
        if (Dialogos.ven(this, "VEN-16-01", "MSG-16-15", new String[] {"Registrar", "Volver"}, "sentido", s) != 0) return;
        CtrlRegistrarDictamen.Registrado r = conReintento("VEN-16-06", "MSG-16-18", () -> ctrl.registrar(c, f, lista, s,
                fundamentacion.getText(), observaciones.getText(), fuera, justificacion.getText(), acta.adjuntos(), Sesion.usuario()));
        if (r == null) return;
        if (r.yaNoVigente()) {
            Dialogos.aceptar(this, "VEN-16-06", "MSG-16-17");
            ventana.menu();
            return;
        }
        if (Dialogos.ven(this, "VEN-16-02", "MSG-16-13", new String[] {"Descargar constancia", "Aceptar"},
                "número", r.numero(), "sentido", s) == 0) {
            Archivos.guardar(this, r.archivo(), r.pdf());
        }
        if (s.equals("No favorable")) Dialogos.aceptar(this, "VEN-16-03", "MSG-16-14");          // CA-06
        ventana.menu();
    }

    @Override
    public boolean puedeSalir() {
        boolean escrito = convocatoria.getSelectedIndex() > 0 || !Formato.texto(fecha.getText()).isEmpty() || !asistentes.vacia()
                || sentido.getSelectedIndex() > 0 || !Formato.texto(fundamentacion.getText()).isEmpty()
                || !Formato.texto(observaciones.getText()).isEmpty() || !acta.adjuntos().isEmpty();
        return !escrito || Dialogos.ven(this, "VEN-16-04", "MSG-16-16", new String[] {"Descartar", "Seguir"}) == 0;
    }

    @Override
    public String cus() {
        return "16";
    }

    @Override
    public String titulo() {
        return "PNT-16-01 Registrar dictamen del CTA";
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-16-07", "MSG-16-19", "Ir a inicio de sesión"};
    }
}
