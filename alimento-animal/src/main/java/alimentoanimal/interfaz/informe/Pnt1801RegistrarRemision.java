package alimentoanimal.interfaz.informe;

import alimentoanimal.app.Sesion;
import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlRegistrarRemision;
import alimentoanimal.entidad.Concepto;
import alimentoanimal.entidad.Informe;
import alimentoanimal.entidad.Listas;
import alimentoanimal.interfaz.comun.Archivos;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.time.LocalDate;
import java.util.List;

/** PNT-18-01 Registrar remisión del informe (CUS-18). */
public class Pnt1801RegistrarRemision extends Pantalla {

    public static void abrir(VentanaPrincipal ventana, String opcion) {
        if (opcion != null && !CtrlRegistrarRemision.tienePermiso(opcion)) {
            Dialogos.aceptar(ventana, "VEN-18-06", "MSG-18-12");
            ventana.menu();
            return;
        }
        CtrlRegistrarRemision ctrl = new CtrlRegistrarRemision();
        List<Informe> l = ventana.actual().conReintento("VEN-18-05", "MSG-18-11", ctrl::informes);
        if (l != null) ventana.mostrar(new Pnt1801RegistrarRemision(ventana, ctrl, l));
    }

    private final CtrlRegistrarRemision ctrl;
    private final List<Informe> informes;
    private final Formulario form = new Formulario();
    private final JLabel aviso = aviso("18.00");
    private final JComboBox<String> informe = new JComboBox<>();
    private final JComboBox<Object> destinatario = new JComboBox<>(), medio = new JComboBox<>();
    private final CampoTexto nombre = new CampoTexto(null, 60), fecha = new CampoTexto("dd/mm/aaaa", 10),
            descripcion = new CampoTexto(null, 60), oficio = CampoTexto.conCaracteres(null, 30, "[A-Za-z0-9/-]");

    private Pnt1801RegistrarRemision(VentanaPrincipal ventana, CtrlRegistrarRemision ctrl, List<Informe> informes) {
        super(ventana);
        setLayout(new BorderLayout(0, 8));
        this.ctrl = ctrl;
        this.informes = informes;
        informe.addItem("");
        for (Informe i : informes) informe.addItem(i.numeroOficial() + " – generado " + Formato.fecha(i.fechaOficial()));
        informe.addActionListener(e -> {
            form.limpiar("18.01");
            comprobarUnico();
        });
        form.agregar("18.01", "Informe oficial", informe);
        destinatario.addItem("");
        Listas.ORGANISMOS.forEach(destinatario::addItem);
        destinatario.addActionListener(e -> {
            form.limpiar("18.02");
            boolean otro = "OTRO".equals(codigo(destinatario));
            if (!otro) nombre.setText("");
            form.visible("18.03", otro);
            revalidate();
            comprobarUnico();
        });
        form.agregar("18.02", "Destinatario", destinatario);
        form.agregar("18.03", "Nombre del destinatario", nombre, fila(nombre, 30));
        form.visible("18.03", false);
        form.agregar("18.04", "Fecha de remisión", fecha, fila(fecha, 10));
        fecha.getDocument().addDocumentListener(PasoInforme.alEscribir(() -> form.limpiar("18.04")));
        fecha.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                if (elegido() != null && CtrlRegistrarRemision.fecha(fecha.getText(), elegido()) == null) {
                    form.marcar("18.04", Mensajes.texto("MSG-18-03"));
                }
            }
        });
        medio.addItem("");
        Listas.MEDIOS_REMISION.forEach(medio::addItem);
        medio.addActionListener(e -> {
            form.limpiar("18.05");
            boolean otro = "Otro".equals(codigo(medio));
            if (!otro) descripcion.setText("");
            form.visible("18.06", otro);
            revalidate();
        });
        form.agregar("18.05", "Medio", medio);
        form.agregar("18.06", "Descripción del medio", descripcion, fila(descripcion, 30));
        form.visible("18.06", false);
        form.agregar("18.07", "N.º de oficio", oficio, fila(oficio, 20));
        oficio.getDocument().addDocumentListener(PasoInforme.alEscribir(() -> form.limpiar("18.07")));
        JButton guardar = boton("18.08", "Guardar remisión", true);
        guardar.addActionListener(e -> guardar());
        JButton cancelar = boton("18.09", "Cancelar", false);
        cancelar.addActionListener(e -> {
            if (puedeSalir()) ventana.menu();
        });
        add(aviso, BorderLayout.NORTH);
        add(arriba(form), BorderLayout.CENTER);
        add(botonera(guardar, cancelar), BorderLayout.SOUTH);
        if (informes.isEmpty()) {                                                              // CA-01
            mostrarAviso(aviso, Mensajes.texto("MSG-18-10"), false);
            guardar.setEnabled(false);
        }
    }

    private static JPanel fila(CampoTexto c, int columnas) {
        c.setColumns(columnas);
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        p.add(c);
        return p;
    }

    private static String codigo(JComboBox<Object> c) {
        return c.getSelectedItem() instanceof Concepto x ? x.codigo() : null;
    }

    private Informe elegido() {
        int i = informe.getSelectedIndex();
        return i <= 0 ? null : informes.get(i - 1);
    }

    /** Paso 8 (VR-04, CA-03). */
    private void comprobarUnico() {
        Informe i = elegido();
        String org = codigo(destinatario);
        if (i == null || org == null || org.equals("OTRO")) return;
        Boolean ya = conReintento("VEN-18-05", "MSG-18-11", () -> ctrl.yaRemitido(i, org, null));
        if (Boolean.TRUE.equals(ya)) {
            Dialogos.aceptar(this, "VEN-18-03", "MSG-18-08", "número", i.numeroOficial(), "destinatario",
                    CtrlRegistrarRemision.destinatario(org, null));
            destinatario.setSelectedIndex(0);
        }
    }

    /** Pasos 18 a 33. */
    private void guardar() {
        boolean hay = false;
        Informe i = elegido();
        String org = codigo(destinatario), m = codigo(medio);
        if (i == null) { form.marcar("18.01", Mensajes.texto("MSG-18-01")); hay = true; }
        if (org == null) { form.marcar("18.02", Mensajes.texto("MSG-18-02")); hay = true; }
        int nn = Formato.texto(nombre.getText()).length();
        if ("OTRO".equals(org) && (nn < 5 || nn > 60)) { form.marcar("18.03", Mensajes.texto("MSG-18-14")); hay = true; }
        LocalDate f = i == null ? null : CtrlRegistrarRemision.fecha(fecha.getText(), i);
        if (f == null) { form.marcar("18.04", Mensajes.texto("MSG-18-03")); hay = true; }
        if (m == null) { form.marcar("18.05", Mensajes.texto("MSG-18-04")); hay = true; }
        int nd = Formato.texto(descripcion.getText()).length();
        if ("Otro".equals(m) && (nd < 5 || nd > 60)) { form.marcar("18.06", Mensajes.texto("MSG-18-06")); hay = true; }
        if (!Formato.texto(oficio.getText()).matches(CtrlRegistrarRemision.PATRON_OFICIO)) {
            form.marcar("18.07", Mensajes.texto("MSG-18-05"));
            hay = true;
        }
        if (hay) return;
        String dest = CtrlRegistrarRemision.destinatario(org, nombre.getText());
        if (Dialogos.ven(this, "VEN-18-01", "MSG-18-09", new String[] {"Registrar", "Volver"}, "destinatario", dest,
                "fecha", Formato.fecha(f)) != 0) {
            return;
        }
        CtrlRegistrarRemision.Registrada r = conReintento("VEN-18-05", "MSG-18-11", () -> ctrl.registrar(i, org, nombre.getText(), f, m,
                descripcion.getText(), oficio.getText(), Sesion.usuario()));
        if (r == null) return;
        if (r.duplicada()) {
            Dialogos.aceptar(this, "VEN-18-03", "MSG-18-08", "número", i.numeroOficial(), "destinatario", dest);
            return;
        }
        if (Dialogos.ven(this, "VEN-18-02", "MSG-18-07", new String[] {"Descargar constancia", "Aceptar"}, "destinatario", dest,
                "número", i.numeroOficial(), "RMS", r.numero()) == 0) {
            Archivos.guardar(this, r.archivo(), r.pdf());
        }
        abrir(ventana, null);                                                                  // paso 33: limpia y recarga
    }

    @Override
    public boolean puedeSalir() {
        boolean escrito = informe.getSelectedIndex() > 0 || destinatario.getSelectedIndex() > 0 || medio.getSelectedIndex() > 0
                || !Formato.texto(fecha.getText()).isEmpty() || !Formato.texto(oficio.getText()).isEmpty();
        return !escrito || Dialogos.ven(this, "VEN-18-04", "MSG-18-13", new String[] {"Descartar", "Seguir"}) == 0;
    }

    @Override
    public String cus() {
        return "18";
    }

    @Override
    public String titulo() {
        return "PNT-18-01 Registrar remisión del informe";
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-18-06", "MSG-18-12", "Ir a inicio de sesión"};
    }
}
