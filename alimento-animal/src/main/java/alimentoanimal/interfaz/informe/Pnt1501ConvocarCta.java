package alimentoanimal.interfaz.informe;

import alimentoanimal.app.Sesion;
import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlConvocarCta;
import alimentoanimal.entidad.Convocatoria;
import alimentoanimal.entidad.Informe;
import alimentoanimal.interfaz.comun.AreaTexto;
import alimentoanimal.interfaz.comun.Archivos;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Pantalla;
import alimentoanimal.interfaz.comun.PanelDesplazable;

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
import java.time.LocalTime;
import java.util.List;

/** PNT-15-01 Convocar al CTA (CUS-15, pasos 1 a 33 y 41 a 43). */
public class Pnt1501ConvocarCta extends Pantalla {

    public static void abrir(VentanaPrincipal ventana, String opcion) {
        if (!CtrlConvocarCta.tienePermiso(opcion)) {
            Dialogos.aceptar(ventana, "VEN-15-06", "MSG-15-18");
            ventana.menu();
            return;
        }
        CtrlConvocarCta ctrl = new CtrlConvocarCta();
        List<Informe> informes = ventana.actual().conReintento("VEN-15-05", "MSG-15-16", ctrl::informes);
        if (informes == null) return;
        ventana.mostrar(new Pnt1501ConvocarCta(ventana, ctrl, informes));
    }

    private final CtrlConvocarCta ctrl;
    private final List<Informe> informes;
    private final Formulario form = new Formulario();
    private final JLabel aviso = aviso("15.00");
    private final JComboBox<String> informe = new JComboBox<>();
    private final CampoTexto fecha = new CampoTexto("dd/mm/aaaa", 10), hora = new CampoTexto("hh:mm", 5),
            lugar = new CampoTexto(null, 120);
    final TablaPersonas expertos = new TablaPersonas(false, "Agregar experto", () -> form.limpiar("15.05"));
    private final AreaTexto orden = new AreaTexto(null, 4, 600);
    private final JButton registrar = boton("15.07", "Registrar convocatoria", true);

    Pnt1501ConvocarCta(VentanaPrincipal ventana, CtrlConvocarCta ctrl, List<Informe> informes) {
        super(ventana);
        setLayout(new BorderLayout(0, 8));
        this.ctrl = ctrl;
        this.informes = informes;
        informe.addItem("");
        informes.forEach(i -> informe.addItem(CtrlConvocarCta.texto(i)));
        informe.addActionListener(e -> alElegir());
        form.agregar("15.01", "Informe borrador", informe);
        fecha.setColumns(10);
        hora.setColumns(5);
        lugar.setColumns(40);
        form.agregar("15.02", "Fecha de la sesión", fecha, fila(fecha));
        form.agregar("15.03", "Hora", hora, fila(hora));
        form.agregar("15.04", "Lugar", lugar, fila(lugar));
        alSalir(fecha, "15.02", () -> ctrl.fecha(fecha.getText()) == null ? Mensajes.texto("MSG-15-02") : null);
        alSalir(hora, "15.03", () -> CtrlConvocarCta.hora(hora.getText()) == null ? Mensajes.texto("MSG-15-03") : null);
        alSalir(lugar, "15.04", () -> CtrlConvocarCta.longitud(lugar.getText(), 5, 120) ? null : Mensajes.texto("MSG-15-04"));
        form.agregar("15.05", "Expertos convocados", expertos.tabla(), expertos);
        orden.getDocument().addDocumentListener(PasoInforme.alEscribir(() -> form.limpiar("15.06")));
        orden.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                if (!CtrlConvocarCta.longitud(orden.getText(), 30, 600)) form.marcar("15.06", Mensajes.texto("MSG-15-11"));
            }
        });
        form.agregar("15.06", "Orden del día", orden, orden.conContador());
        registrar.addActionListener(e -> registrar());
        JButton cancelar = boton("15.08", "Cancelar", false);
        cancelar.addActionListener(e -> {
            if (puedeSalir()) ventana.menu();
        });
        JScrollPane scroll = new JScrollPane(new PanelDesplazable(form));
        scroll.setBorder(BorderFactory.createEmptyBorder());
        add(aviso, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(botonera(registrar, cancelar), BorderLayout.SOUTH);
        if (informes.isEmpty()) {                                                              // CA-01
            mostrarAviso(aviso, Mensajes.texto("MSG-15-15"), true);
            registrar.setEnabled(false);
        }
    }

    private static JPanel fila(java.awt.Component c) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        p.add(c);
        return p;
    }

    private void alSalir(CampoTexto c, String id, java.util.function.Supplier<String> regla) {
        c.getDocument().addDocumentListener(PasoInforme.alEscribir(() -> form.limpiar(id)));
        c.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                String error = regla.get();
                if (error != null) form.marcar(id, error);
            }
        });
    }

    private Informe elegido() {
        int i = informe.getSelectedIndex();
        return i <= 0 ? null : informes.get(i - 1);
    }

    /** Paso 7 (CA-03): el informe ya tiene una convocatoria vigente. */
    private void alElegir() {
        form.limpiar("15.01");
        Informe i = elegido();
        if (i == null) return;
        String vigente = conReintento("VEN-15-05", "MSG-15-16", () -> ctrl.vigente(i.id()));
        if (vigente != null) {
            Dialogos.aceptar(this, "VEN-15-04", "MSG-15-12", "número", vigente);
            informe.setSelectedIndex(0);
            form.marcar("15.01", Mensajes.texto("MSG-15-12", "número", vigente));
        }
    }

    /** Pasos 17 a 33. */
    private void registrar() {
        boolean hay = false;
        Informe i = elegido();
        if (i == null) { form.marcar("15.01", Mensajes.texto("MSG-15-01")); hay = true; }
        LocalDate f = ctrl.fecha(fecha.getText());
        if (f == null) { form.marcar("15.02", Mensajes.texto("MSG-15-02")); hay = true; }
        LocalTime h = CtrlConvocarCta.hora(hora.getText());
        if (h == null) { form.marcar("15.03", Mensajes.texto("MSG-15-03")); hay = true; }
        if (!CtrlConvocarCta.longitud(lugar.getText(), 5, 120)) { form.marcar("15.04", Mensajes.texto("MSG-15-04")); hay = true; }
        if (!CtrlConvocarCta.longitud(orden.getText(), 30, 600)) { form.marcar("15.06", Mensajes.texto("MSG-15-11")); hay = true; }
        List<Convocatoria.Participante> exp = expertos.filas();
        List<String> errores = CtrlConvocarCta.erroresExpertos(exp);
        if (!errores.isEmpty()) { form.marcar("15.05", String.join(" ", errores)); hay = true; }
        mostrarAviso(aviso, hay ? "Corrija los campos marcados" : null, true);
        if (hay) return;
        if (Dialogos.ven(this, "VEN-15-01", "MSG-15-19", new String[] {"Registrar", "Volver"},
                "fecha", Formato.fecha(f), "hora", hora.getText().trim()) != 0) {
            return;
        }
        CtrlConvocarCta.Registrada r = conReintento("VEN-15-05", "MSG-15-16", () -> ctrl.registrar(i, f.atTime(h), lugar.getText(),
                orden.getText(), exp, Sesion.usuario()));
        if (r == null) return;
        if (r.vigente() != null) {                                                              // paso 19
            Dialogos.aceptar(this, "VEN-15-04", "MSG-15-12", "número", r.vigente());
            return;
        }
        if (Dialogos.ven(this, "VEN-15-02", "MSG-15-13", new String[] {"Descargar citación", "Aceptar"}, "número", r.numero()) == 0) {
            Archivos.guardar(this, r.archivo(), r.pdf());
        }
        Pnt1502Convocatorias.abrir(ventana, null, r.id());
    }

    @Override
    public boolean puedeSalir() {
        boolean escrito = informe.getSelectedIndex() > 0 || !Formato.texto(fecha.getText()).isEmpty()
                || !Formato.texto(hora.getText()).isEmpty() || !Formato.texto(lugar.getText()).isEmpty()
                || !expertos.vacia() || !Formato.texto(orden.getText()).isEmpty();
        return !escrito || Dialogos.ven(this, "VEN-15-03", "MSG-15-14", new String[] {"Descartar", "Seguir"}) == 0;
    }

    @Override
    public String cus() {
        return "15";
    }

    @Override
    public String titulo() {
        return "PNT-15-01 Convocar al CTA";
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-15-06", "MSG-15-17", "Ir a inicio de sesión"};
    }
}
