package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlRegistrarRectificacion;
import alimentoanimal.control.CtrlRegistrarRectificacion.Correccion;
import alimentoanimal.control.Errores;
import alimentoanimal.entidad.Objecion;
import alimentoanimal.entidad.Senalamiento;
import alimentoanimal.entidad.TipoDocumento;
import alimentoanimal.interfaz.comun.Archivos;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.PanelDesplazable;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** PNT-04-02 Registrar rectificación recibida (CUS-04, pasos 12 a 38). */
class Pnt0402RegistrarRectificacion extends Pantalla {

    private static final int VALOR = 1, NO_APLICA = 2, JUSTIFICACION = 3;

    private final CtrlRegistrarRectificacion ctrl;
    private final CtrlRegistrarRectificacion.Apertura apertura;
    private final Objecion objecion;
    private final Pnt0401PartesObjetados lista;
    private final Formulario form = new Formulario();
    private final JLabel aviso = aviso("2.00");
    private final String ahoraInicial = Formato.fechaHora(LocalDateTime.now());
    private final CampoTexto recepcion = new CampoTexto("dd/mm/aaaa hh:mm", 16);
    private final JComboBox<String> medio = new JComboBox<>(new String[] {"", "Papel", "Excel"});
    private final DefaultTableModel correcciones;
    private final JTable tablaCorrecciones;
    private final PanelAdjuntos planilla;
    private final JButton registrar = boton("2.06", "Registrar", true);

    Pnt0402RegistrarRectificacion(VentanaPrincipal ventana, CtrlRegistrarRectificacion ctrl,
                                  CtrlRegistrarRectificacion.Apertura apertura, Pnt0401PartesObjetados lista) {
        super(ventana);
        this.ctrl = ctrl;
        this.apertura = apertura;
        this.objecion = apertura.parte().objecion();
        this.lista = lista;

        form.agregar("2.01", "Objeción", datosObjecion());
        recepcion.setText(ahoraInicial);
        recepcion.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { alCambiarRecepcion(); }
            public void removeUpdate(DocumentEvent e) { alCambiarRecepcion(); }
            public void changedUpdate(DocumentEvent e) { alCambiarRecepcion(); }
        });
        form.agregar("2.02", "Fecha y hora de recepción", recepcion);
        medio.addActionListener(e -> form.limpiar("2.03"));
        form.agregar("2.03", "Medio de recepción", medio);

        correcciones = new DefaultTableModel(new String[] {"Sección o campo", "Valor corregido (1 a 300)", "No aplica",
                "Justificación (10 a 300)"}, 0) {
            @Override
            public Class<?> getColumnClass(int c) {
                return c == NO_APLICA ? Boolean.class : String.class;
            }

            @Override
            public boolean isCellEditable(int f, int c) {                                    // paso 16
                boolean noAplica = Boolean.TRUE.equals(getValueAt(f, NO_APLICA));
                return c == NO_APLICA || (c == VALOR && !noAplica) || (c == JUSTIFICACION && noAplica);
            }

            @Override
            public void setValueAt(Object v, int f, int c) {
                super.setValueAt(v, f, c);
                if (c == NO_APLICA) {
                    super.setValueAt("", f, Boolean.TRUE.equals(v) ? VALOR : JUSTIFICACION);
                }
            }
        };
        for (Senalamiento s : apertura.senalamientos()) {
            correcciones.addRow(new Object[] {s.seccion() + ": " + s.descripcion(), "", Boolean.FALSE, ""});
        }
        tablaCorrecciones = new JTable(correcciones);
        tablaCorrecciones.setRowHeight(26);
        tablaCorrecciones.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        tablaCorrecciones.getColumnModel().getColumn(VALOR).setCellEditor(new DefaultCellEditor(new CampoTexto(null, 300)));
        tablaCorrecciones.getColumnModel().getColumn(JUSTIFICACION).setCellEditor(new DefaultCellEditor(new CampoTexto(null, 300)));
        int[] anchos = {280, 220, 70, 220};
        for (int i = 0; i < anchos.length; i++) tablaCorrecciones.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        correcciones.addTableModelListener(e -> form.limpiar("2.04"));
        JScrollPane sCorr = new JScrollPane(tablaCorrecciones);
        sCorr.setPreferredSize(new Dimension(600, 26 * Math.max(apertura.senalamientos().size(), 2) + 28));
        form.agregar("2.04", "Correcciones por señalamiento", tablaCorrecciones, sCorr);
        planilla = new PanelAdjuntos(ctrl::revisarArchivo, new TipoDocumento[] {TipoDocumento.PLANILLA_RECTIFICADA},
                "VEN-04-06", ctrl.maxAdjuntos());
        planilla.alCambiar(() -> form.limpiar("2.05"));
        form.agregar("2.05", "Planilla rectificada", planilla, planilla);

        registrar.addActionListener(e -> registrar());
        JButton cancelar = boton("2.07", "Cancelar", false);
        cancelar.addActionListener(e -> {
            if (puedeSalir()) volverALista();
        });
        JScrollPane scroll = new JScrollPane(new PanelDesplazable(form));
        scroll.setBorder(BorderFactory.createEmptyBorder());
        add(aviso, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(botonera(registrar, cancelar), BorderLayout.SOUTH);
        alCambiarRecepcion();
    }

    private JPanel datosObjecion() {
        boolean incumplida = "Incumplida".equals(objecion.estado());
        String[] t = {"Parte", "N.º de notificación", "Motivos", "Fecha límite", "Incumplimiento"};
        String[] v = {apertura.parte().parte().numero() + " · " + apertura.parte().parte().entidad(), objecion.numero(),
                String.join("; ", objecion.motivosMarcados()), Formato.fechaHora(objecion.fechaLimite()),
                incumplida ? "Aviso " + objecion.numeroAviso() : null};
        int n = incumplida ? 5 : 4;
        JPanel p = new JPanel(new GridLayout(2, n, 10, 2));
        for (int i = 0; i < n; i++) {
            JLabel l = new JLabel(t[i]);
            l.setFont(l.getFont().deriveFont(Font.PLAIN, 11f));
            p.add(l);
        }
        for (int i = 0; i < n; i++) p.add(soloLectura(v[i]));
        return p;
    }

    private static JTextField soloLectura(String t) {
        JTextField f = new JTextField(t, 10);
        f.setEditable(false);
        f.setCaretPosition(0);
        return f;
    }

    /** Paso 14 (CA-04): aviso MSG-04-10 si la recepción es posterior a la fecha límite; no bloquea. */
    private void alCambiarRecepcion() {
        form.limpiar("2.02");
        boolean fuera = CtrlRegistrarRectificacion.fueraDePlazo(objecion, Formato.fechaHora(recepcion.getText()));
        mostrarAviso(aviso, fuera ? Mensajes.texto("MSG-04-10", "fecha límite", Formato.fechaHora(objecion.fechaLimite())) : null, false);
        aviso.setForeground(Pnt0101DatosParte.AMBAR);
    }

    private List<Correccion> filas() {
        if (tablaCorrecciones.isEditing()) tablaCorrecciones.getCellEditor().stopCellEditing();
        List<Correccion> r = new ArrayList<>();
        for (int i = 0; i < apertura.senalamientos().size(); i++) {
            r.add(new Correccion(apertura.senalamientos().get(i), (String) correcciones.getValueAt(i, VALOR),
                    Boolean.TRUE.equals(correcciones.getValueAt(i, NO_APLICA)), (String) correcciones.getValueAt(i, JUSTIFICACION)));
        }
        return r;
    }

    /** Pasos 19 a 36. */
    private void registrar() {
        String m = medio.getSelectedIndex() > 0 ? (String) medio.getSelectedItem() : null;
        List<Correccion> filas = filas();
        Errores e = CtrlRegistrarRectificacion.validar(objecion, recepcion.getText(), m, filas, planilla.adjuntos(),
                LocalDateTime.now());
        form.mostrar(e);                                                                      // CA-03, CA-05
        if (e.hay()) {
            return;
        }
        LocalDateTime r = Formato.fechaHora(recepcion.getText());
        if (CtrlRegistrarRectificacion.fueraDePlazo(objecion, r) && Dialogos.ven(this, "VEN-04-03", "MSG-04-10",
                new String[] {"Continuar", "Revisar fecha"}, "fecha límite", Formato.fechaHora(objecion.fechaLimite())) != 0) {
            recepcion.requestFocusInWindow();
            return;
        }
        if (Dialogos.ven(this, "VEN-04-01", "MSG-04-12", new String[] {"Sí, registrar", "No"},
                "número", apertura.parte().parte().numero()) != 0) {
            return;
        }
        CtrlRegistrarRectificacion.Registrada g = conReintento("VEN-04-08", "MSG-04-15",
                () -> ctrl.registrar(apertura, r, m, filas, planilla.adjuntos()));
        if (g == null) {
            return;                                                                           // CA-09: conserva lo escrito
        }
        if (g.estadoActual() != null) {                                                       // CA-07
            Dialogos.aceptar(this, "VEN-04-05", "MSG-04-14", "número", apertura.parte().parte().numero(), "estado", g.estadoActual());
            volverALista();
            return;
        }
        if (Dialogos.ven(this, "VEN-04-02", "MSG-04-11", new String[] {"Descargar acuse", "Aceptar"},
                "número", apertura.parte().parte().numero(), "número de acuse", g.acuse()) == 0) {
            Archivos.guardar(this, g.archivo(), g.pdf());                                     // paso 34
        }
        volverALista();
    }

    private void volverALista() {
        lista.recargar();
        ventana.mostrar(lista);
    }

    private boolean hayDatos() {
        boolean escrito = filas().stream().anyMatch(c -> c.noAplica() || !c.valor().isBlank() || !c.justificacion().isBlank());
        return escrito || medio.getSelectedIndex() > 0 || !planilla.adjuntos().isEmpty()
                || !recepcion.getText().equals(ahoraInicial);
    }

    /** Pasos 37-38 (CA-08). */
    @Override
    public boolean puedeSalir() {
        return !hayDatos() || Dialogos.ven(this, "VEN-04-04", "MSG-04-13", new String[] {"Salir", "Seguir editando"}) == 0;
    }

    @Override
    public String cus() {
        return "04";
    }

    @Override
    public String titulo() {
        return "Registrar rectificación recibida — " + apertura.parte().parte().numero();
    }

    @Override
    public JButton botonPorDefecto() {
        return registrar;
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-04-07", "MSG-04-16", "Ir a inicio de sesión"};
    }
}
