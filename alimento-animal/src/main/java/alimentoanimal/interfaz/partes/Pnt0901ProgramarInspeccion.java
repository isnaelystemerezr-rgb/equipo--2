package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlProgramarInspeccion;
import alimentoanimal.control.Errores;
import alimentoanimal.entidad.Concepto;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.Parcela;
import alimentoanimal.entidad.Parte;
import alimentoanimal.interfaz.comun.AreaTexto;
import alimentoanimal.interfaz.comun.Archivos;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Contador;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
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
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * PNT-09-01 Programar inspección técnica (CUS-09, pasos 1 a 43). Se abre desde PNT-02-02 con el resultado
 * «Requiere inspección»; el parte sigue reservado por CUS-02 mientras esta pantalla está abierta.
 */
class Pnt0901ProgramarInspeccion extends Pantalla {

    private static final int NOMBRE = 0, CULTIVO = 1, DECLARADA = 2;

    /** Pasos 2 a 5. */
    static void abrir(VentanaPrincipal ventana, Pnt0202VerificarParte llamador, Parte parte, Pnt0201PartesPendientes lista) {
        if (!CtrlProgramarInspeccion.tienePermiso("Programar inspección técnica")) {        // CA-15
            Dialogos.aceptar(ventana, "VEN-09-05", "MSG-09-23");
            ventana.menu();
            return;
        }
        CtrlProgramarInspeccion ctrl = new CtrlProgramarInspeccion();
        CtrlProgramarInspeccion.Inicio ini = llamador.conReintento("VEN-09-09", "MSG-09-21", () -> ctrl.iniciar(parte));
        if (ini == null) {
            return;
        }
        if (ini.estadoActual() != null || ini.ordenActiva() != null) {                       // paso 3, CA-08
            noDisponible(llamador, parte, ini.estadoActual(), ini.ordenActiva());
            llamador.alCerrar();
            lista.recargar();
            ventana.mostrar(lista);
            return;
        }
        ventana.mostrar(new Pnt0901ProgramarInspeccion(ventana, ctrl, llamador, parte, lista, ini));
    }

    /** VEN-09-05 con MSG-09-10 (cambió el estado) o MSG-09-24 (ya tiene una orden activa). */
    private static void noDisponible(java.awt.Component padre, Parte parte, String estado, String orden) {
        if (estado != null) {
            Dialogos.aceptar(padre, "VEN-09-05", "MSG-09-10", "número", parte.numero(), "estado", estado);
        } else {
            Dialogos.aceptar(padre, "VEN-09-05", "MSG-09-24", "orden", orden);
        }
    }

    private final CtrlProgramarInspeccion ctrl;
    private final Pnt0202VerificarParte llamador;
    private final Parte parte;
    private final Pnt0201PartesPendientes lista;
    private final CtrlProgramarInspeccion.Inicio inicio;
    private final Formulario form = new Formulario();
    private final JComboBox<Object> motivo = new JComboBox<>();
    private final AreaTexto justificacion = new AreaTexto(null, 3, 500);
    private final CampoTexto fecha = new CampoTexto("dd/mm/aaaa", 10);
    private final CampoTexto lugar = new CampoTexto(null, 120);
    private final DefaultTableModel parcelas;
    private final JTable tablaParcelas;
    private final JButton agregarParcela = new JButton("Agregar parcela");
    private final CampoTexto representante = CampoTexto.conCaracteres(null, 80, "[A-Za-zÁÉÍÓÚáéíóúÑñ ]");
    private final JButton programar = boton("6.08", "Programar", true);

    private Pnt0901ProgramarInspeccion(VentanaPrincipal ventana, CtrlProgramarInspeccion ctrl, Pnt0202VerificarParte llamador,
                                       Parte parte, Pnt0201PartesPendientes lista, CtrlProgramarInspeccion.Inicio inicio) {
        super(ventana);
        this.ctrl = ctrl;
        this.llamador = llamador;
        this.parte = parte;
        this.lista = lista;
        this.inicio = inicio;

        form.agregar("6.01", "Datos del parte", datos());
        motivo.addItem("");
        Listas.MOTIVOS_INSPECCION.forEach(motivo::addItem);
        motivo.addActionListener(e -> form.limpiar("6.02"));
        form.agregar("6.02", "Motivo de la inspección", motivo);
        justificacion.getDocument().addDocumentListener(limpiar("6.03"));                    // paso 7: no valida aún
        form.agregar("6.03", "Justificación (50 a 500 caracteres)", justificacion, justificacion.conContador());
        fecha.setColumns(10);
        fecha.getDocument().addDocumentListener(limpiar("6.04"));
        fecha.addFocusListener(new FocusAdapter() {                                          // paso 9
            @Override
            public void focusLost(FocusEvent e) {
                String error = CtrlProgramarInspeccion.errorFormato(fecha.getText());
                if (error != null) form.marcar("6.04", error);
            }
        });
        JPanel pFecha = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pFecha.add(fecha);
        pFecha.add(new JLabel("   Hasta " + ctrl.diasMax() + " días naturales adelante."));
        form.agregar("6.04", "Fecha programada", fecha, pFecha);
        lugar.setText(inicio.lugar());
        lugar.setCaretPosition(0);
        lugar.getDocument().addDocumentListener(limpiar("6.05"));
        form.agregar("6.05", "Lugar o finca", lugar, Contador.de(lugar, lugar, 120));

        parcelas = new DefaultTableModel(new String[] {"Parcela (1 a 60 caracteres)", "Cultivo/uso", "Superficie declarada (ha)"}, 0) {
            @Override
            public boolean isCellEditable(int f, int c) {                                    // la declarada no se edita
                return c == NOMBRE || (c == CULTIVO && getValueAt(f, DECLARADA) == null);
            }
        };
        for (Parcela p : inicio.parcelas()) {
            parcelas.addRow(new Object[] {p.nombre(), Pnt0901ProgramarInspeccion.cultivo(inicio, p.cultivo()), p.declarada()});
        }
        tablaParcelas = new JTable(parcelas);
        tablaParcelas.setRowHeight(24);
        tablaParcelas.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaParcelas.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        tablaParcelas.getColumnModel().getColumn(NOMBRE).setCellEditor(new DefaultCellEditor(new CampoTexto(null, 60)));
        tablaParcelas.getColumnModel().getColumn(CULTIVO).setCellEditor(
                new DefaultCellEditor(new JComboBox<>(inicio.cultivos().toArray(new Concepto[0]))));
        tablaParcelas.getColumnModel().getColumn(DECLARADA).setCellRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object v) {                                              // agregada a mano: en blanco
                setHorizontalAlignment(RIGHT);
                setText(v == null ? "" : Formato.decimal((BigDecimal) v, 2));
            }
        });
        int[] anchos = {320, 200, 170};
        for (int i = 0; i < anchos.length; i++) tablaParcelas.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        parcelas.addTableModelListener(e -> {
            form.limpiar("6.06");
            agregarParcela.setEnabled(parcelas.getRowCount() < CtrlProgramarInspeccion.MAX_PARCELAS);
        });
        JScrollPane sParcelas = new JScrollPane(tablaParcelas);
        sParcelas.setPreferredSize(new Dimension(620, 24 * 5 + 26));
        agregarParcela.addActionListener(e -> {                                              // paso 13
            parcelas.addRow(new Object[] {"", inicio.cultivos().get(0), null});
            int f = parcelas.getRowCount() - 1;
            tablaParcelas.setRowSelectionInterval(f, f);
            tablaParcelas.editCellAt(f, NOMBRE);
            tablaParcelas.getEditorComponent().requestFocusInWindow();
        });
        JButton quitar = new JButton("Quitar parcela");
        quitar.addActionListener(e -> {
            if (tablaParcelas.isEditing()) tablaParcelas.getCellEditor().cancelCellEditing();
            int f = tablaParcelas.getSelectedRow();
            if (f >= 0) parcelas.removeRow(f);
        });
        JPanel botonesParcelas = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        botonesParcelas.add(agregarParcela);
        botonesParcelas.add(quitar);
        JPanel pParcelas = new JPanel(new BorderLayout(0, 4));
        pParcelas.add(sParcelas, BorderLayout.CENTER);
        pParcelas.add(botonesParcelas, BorderLayout.SOUTH);
        form.agregar("6.06", "Parcelas a medir (máximo 20)", tablaParcelas, pParcelas);
        representante.getDocument().addDocumentListener(limpiar("6.07"));
        form.agregar("6.07", "Representante que acompañará", representante);

        programar.addActionListener(e -> programar());
        JButton cancelar = boton("6.09", "Cancelar", false);
        cancelar.addActionListener(e -> {                                                    // pasos 41-43
            if (puedeSalir()) ventana.mostrar(llamador);
        });
        JScrollPane scroll = new JScrollPane(new PanelDesplazable(form));
        scroll.setBorder(BorderFactory.createEmptyBorder());
        add(scroll, BorderLayout.CENTER);
        add(botonera(programar, cancelar), BorderLayout.SOUTH);
    }

    private static Concepto cultivo(CtrlProgramarInspeccion.Inicio ini, String codigo) {
        return ini.cultivos().stream().filter(c -> c.codigo().equals(codigo)).findFirst().orElse(new Concepto(codigo, codigo));
    }

    private DocumentListener limpiar(String id) {
        return new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { form.limpiar(id); }
            public void removeUpdate(DocumentEvent e) { form.limpiar(id); }
            public void changedUpdate(DocumentEvent e) { form.limpiar(id); }
        };
    }

    private JPanel datos() {
        JPanel p = new JPanel(new GridLayout(2, 4, 10, 2));
        String[] t = {"N.º de registro", "Entidad", "Categoría", "Período"};
        String[] v = {parte.numero(), parte.codigoEntidad() + " – " + parte.entidad(), parte.categoria().nombre,
                Pnt0101DatosParte.mesAnio(parte.periodo())};
        for (String x : t) {
            JLabel l = new JLabel(x);
            l.setFont(l.getFont().deriveFont(Font.PLAIN, 11f));
            p.add(l);
        }
        for (String x : v) {
            JTextField f = new JTextField(x, 10);
            f.setEditable(false);
            f.setCaretPosition(0);
            p.add(f);
        }
        return p;
    }

    private Concepto motivoElegido() {
        return motivo.getSelectedItem() instanceof Concepto c ? c : null;
    }

    private List<Parcela> filas() {
        if (tablaParcelas.isEditing()) tablaParcelas.getCellEditor().stopCellEditing();
        List<Parcela> r = new ArrayList<>();
        for (int i = 0; i < parcelas.getRowCount(); i++) {
            r.add(Parcela.nueva((String) parcelas.getValueAt(i, NOMBRE), ((Concepto) parcelas.getValueAt(i, CULTIVO)).codigo(),
                    (BigDecimal) parcelas.getValueAt(i, DECLARADA)));
        }
        return r;
    }

    /** Pasos 16 a 40. */
    private void programar() {
        List<Parcela> filas = filas();
        Errores e = CtrlProgramarInspeccion.validar(motivoElegido(), justificacion.getText(), fecha.getText(),
                lugar.getText(), filas, representante.getText(), LocalDate.now(), ctrl.diasMax());
        form.mostrar(e);                                                                      // paso 22
        if (e.hay()) {
            return;
        }
        LocalDate f = Formato.fecha(fecha.getText());
        Boolean noHabil = conReintento("VEN-09-09", "MSG-09-21", () -> ctrl.diaNoHabil(f));
        if (noHabil == null) {
            return;
        }
        if (noHabil && Dialogos.ven(this, "VEN-09-03", "MSG-09-05", new String[] {"Programar igual", "Cambiar fecha"},
                "fecha", Formato.fecha(f)) != 0) {                                            // pasos 23-26, CA-04
            fecha.requestFocusInWindow();
            return;
        }
        if (Dialogos.ven(this, "VEN-09-01", "MSG-09-12", new String[] {"Sí, programar", "No"},
                "número", parte.numero(), "fecha", Formato.fecha(f)) != 0) {
            return;                                                                           // pasos 27-28
        }
        CtrlProgramarInspeccion.Programada r = conReintento("VEN-09-09", "MSG-09-21", () -> ctrl.programar(parte,
                motivoElegido(), justificacion.getText(), f, lugar.getText(), filas, representante.getText()));
        if (r == null) {
            return;                                                                           // CA-14: conserva lo escrito
        }
        if (r.estadoActual() != null || r.ordenActiva() != null) {                           // paso 30, CA-08
            noDisponible(this, parte, r.estadoActual(), r.ordenActiva());
            alCerrar();
            lista.recargar();
            ventana.mostrar(lista);
            return;
        }
        alCerrar();                                                                           // paso 32: libera la reserva
        if (Dialogos.ven(this, "VEN-09-02", "MSG-09-11", new String[] {"Descargar orden", "Aceptar"},
                "fecha", Formato.fecha(r.fecha()), "número de orden", r.numero()) == 0) {
            Archivos.guardar(this, r.archivo(), r.pdf());                                     // pasos 37-38
        }
        Pnt0902InspeccionesProgramadas.abrir(ventana, "Inspecciones programadas");          // pasos 39-40
    }

    private boolean hayDatos() {
        List<Parcela> f = filas();
        boolean mismasParcelas = f.size() == inicio.parcelas().size();
        for (int i = 0; mismasParcelas && i < f.size(); i++) {
            mismasParcelas = f.get(i).nombre().equals(inicio.parcelas().get(i).nombre());
        }
        return motivoElegido() != null || !Formato.texto(justificacion.getText()).isEmpty()
                || !Formato.texto(fecha.getText()).isEmpty() || !lugar.getText().equals(inicio.lugar()) || !mismasParcelas
                || !Formato.texto(representante.getText()).isEmpty();
    }

    /** Pasos 42-43 (CA-09). */
    @Override
    public boolean puedeSalir() {
        return !hayDatos() || Dialogos.ven(this, "VEN-09-04", "MSG-09-13", new String[] {"Salir", "Seguir editando"}) == 0;
    }

    @Override
    public Pantalla llamador() {
        return llamador;
    }

    /** La reserva es la de PNT-02-02: se libera con ella. */
    @Override
    public void alCerrar() {
        llamador.alCerrar();
    }

    @Override
    public String cus() {
        return "09";
    }

    @Override
    public String titulo() {
        return "Programar inspección técnica — " + parte.numero();
    }

    @Override
    public JButton botonPorDefecto() {
        return programar;
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-09-08", "MSG-09-22", "Ir a inicio de sesión"};
    }
}
