package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlRegistrarActa;
import alimentoanimal.control.CtrlRegistrarActa.Medicion;
import alimentoanimal.control.Errores;
import alimentoanimal.control.SuperficiesParte;
import alimentoanimal.entidad.Adjunto;
import alimentoanimal.entidad.Concepto;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.OrdenInspeccion;
import alimentoanimal.entidad.Parcela;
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

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.TableModelEvent;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** PNT-10-02 Acta de inspección en campo (CUS-10, pasos 12 a 65). */
class Pnt1002ActaInspeccion extends Pantalla {

    private static final int PARCELA = 0, CULTIVO = 1, DECLARADA = 2, MEDIDA = 3, METODO = 4, DIF = 5, OBSERVACION = 6;
    private static final DateTimeFormatter MES_ANIO = DateTimeFormatter.ofPattern("MM/uuuu");
    private static final Color FONDO_ERROR = new Color(0xF8, 0xD7, 0xD4);

    private final CtrlRegistrarActa ctrl;
    private final CtrlRegistrarActa.Apertura apertura;
    private final OrdenInspeccion orden;
    private final List<Parcela> parcelas;
    private final Pnt1001InspeccionesPendientes lista;
    private final Formulario form = new Formulario();
    private final JLabel avisoError = aviso("2.00");
    private final JLabel avisoMayor = aviso("2.00b");
    private final String hoyTexto = Formato.fecha(LocalDate.now());
    private final CampoTexto fecha = new CampoTexto("dd/mm/aaaa", 10);
    private final DefaultTableModel mediciones;
    private final JTable tabla;
    /** Celdas marcadas en rojo: [fila][0] medida, [1] método, [2] observación. */
    private boolean[][] marcas;
    private final JComboBox<String> resultado = new JComboBox<>(new String[] {"", Listas.CONFORME, Listas.CON_AJUSTE});
    private final JCheckBox declaracion = new JCheckBox("Declaro haber realizado la inspección y firmar el acta");
    private final CampoTexto nombre = CampoTexto.conCaracteres(null, 80, "[A-Za-zÁÉÍÓÚáéíóúÑñ ]");
    private final CampoTexto cargo = new CampoTexto(null, 80);
    private final JComboBox<Object> firma = new JComboBox<>();
    private final PanelAdjuntos actaFirmada;
    private final AreaTexto constancia = new AreaTexto(null, 4, 500);
    private final JButton cerrar = boton("2.10", "Cerrar acta", true);

    Pnt1002ActaInspeccion(VentanaPrincipal ventana, CtrlRegistrarActa ctrl, CtrlRegistrarActa.Apertura apertura,
                          Pnt1001InspeccionesPendientes lista) {
        super(ventana);
        this.ctrl = ctrl;
        this.apertura = apertura;
        this.orden = apertura.orden();
        this.parcelas = apertura.parcelas();
        this.lista = lista;
        this.marcas = new boolean[parcelas.size()][3];

        form.agregar("2.01", "Datos de la orden", datos());
        fecha.setColumns(10);
        fecha.setText(hoyTexto);
        fecha.getDocument().addDocumentListener(limpiar("2.02"));
        fecha.addFocusListener(new FocusAdapter() {                                          // pasos 14-15
            @Override
            public void focusLost(FocusEvent e) {
                String error = CtrlRegistrarActa.errorFecha(fecha.getText(), orden.fechaOrden(), LocalDate.now());
                if (error != null) form.marcar("2.02", error);
            }
        });
        JPanel pFecha = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pFecha.add(fecha);
        form.agregar("2.02", "Fecha de realización", fecha, pFecha);

        mediciones = new DefaultTableModel(new String[] {"Parcela", "Cultivo/uso", "Declarada (ha)", "Medida (ha)", "Método",
                "Dif. %", "Observación"}, 0) {
            @Override
            public boolean isCellEditable(int f, int c) {                                    // no se agregan ni quitan filas
                return c == MEDIDA || c == METODO || c == OBSERVACION;
            }
        };
        for (Parcela p : parcelas) {
            mediciones.addRow(new Object[] {p.nombre(), SuperficiesParte.cultivo(orden.parte().categoria(), p.cultivo()).nombre(),
                    Formato.decimal(p.declarada(), 2), "", null, "", ""});
        }
        tabla = new JTable(mediciones);
        tabla.setRowHeight(26);
        tabla.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        tabla.getColumnModel().getColumn(MEDIDA).setCellEditor(new DefaultCellEditor(CampoTexto.numero(8, true)));
        tabla.getColumnModel().getColumn(METODO).setCellEditor(new DefaultCellEditor(
                new JComboBox<>(Listas.METODOS_MEDICION.toArray(new Concepto[0]))));
        tabla.getColumnModel().getColumn(OBSERVACION).setCellEditor(new DefaultCellEditor(new CampoTexto(null, 300)));
        tabla.setDefaultRenderer(Object.class, new Celda());
        int[] anchos = {140, 110, 90, 90, 100, 60, 240};
        for (int i = 0; i < anchos.length; i++) tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        mediciones.addTableModelListener(this::alEditar);
        JScrollPane sTabla = new JScrollPane(tabla);
        sTabla.setPreferredSize(new Dimension(760, 26 * Math.min(Math.max(parcelas.size(), 2), 10) + 28));
        form.agregar("2.03", "Mediciones por parcela", tabla, sTabla);

        resultado.addActionListener(e -> form.limpiar("2.04"));
        form.agregar("2.04", "Resultado", resultado);
        declaracion.addActionListener(e -> form.limpiar("2.05"));
        form.agregar("2.05", "Firma del Especialista", declaracion);
        nombre.setColumns(20);
        cargo.setColumns(20);
        JPanel representante = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        representante.add(new JLabel("Nombre"));
        representante.add(nombre);
        representante.add(new JLabel("Cargo"));
        representante.add(cargo);
        FocusAdapter alSalirRepresentante = new FocusAdapter() {                             // pasos 27-28
            @Override
            public void focusLost(FocusEvent e) {
                String error = CtrlRegistrarActa.errorRepresentante(nombre.getText(), cargo.getText());
                if (error != null) form.marcar("2.06", error);
            }
        };
        nombre.addFocusListener(alSalirRepresentante);
        cargo.addFocusListener(alSalirRepresentante);
        nombre.getDocument().addDocumentListener(limpiar("2.06"));
        cargo.getDocument().addDocumentListener(limpiar("2.06"));
        form.agregar("2.06", "Representante de la entidad", nombre, representante);
        firma.addItem("");
        Listas.FIRMAS.forEach(firma::addItem);
        firma.addActionListener(e -> alElegirFirma());
        form.agregar("2.07", "Firma del representante", firma);
        actaFirmada = new PanelAdjuntos(ctrl::revisarArchivo, new TipoDocumento[] {TipoDocumento.ACTA_INSPECCION}, null,
                texto -> form.marcar("2.08", texto), 1, true,
                "PDF, JPG o PNG, hasta " + ctrl.maxMb() + " MB, con las firmas del Especialista y del representante.");
        actaFirmada.alCambiar(() -> form.limpiar("2.08"));
        form.agregar("2.08", "Acta firmada (archivo)", actaFirmada, actaFirmada);
        constancia.getDocument().addDocumentListener(limpiar("2.09"));
        form.agregar("2.09", "Constancia de oficio", constancia, constancia.conContador());
        form.visible("2.08", false);                                                         // paso 12: ocultas hasta 2.07
        form.visible("2.09", false);

        cerrar.addActionListener(e -> cerrar());
        JButton cancelar = boton("2.11", "Cancelar", false);
        cancelar.addActionListener(e -> {                                                    // pasos 63-65
            if (puedeSalir()) volverALista();
        });
        avisoMayor.setForeground(Pnt0101DatosParte.AMBAR);
        JPanel avisos = new JPanel();
        avisos.setLayout(new BoxLayout(avisos, BoxLayout.Y_AXIS));
        avisos.add(avisoError);
        avisos.add(avisoMayor);
        JScrollPane scroll = new JScrollPane(new PanelDesplazable(form));
        scroll.setBorder(BorderFactory.createEmptyBorder());
        add(avisos, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(botonera(cerrar, cancelar), BorderLayout.SOUTH);
    }

    private JPanel datos() {
        String[] t = {"Orden", "Parte", "Entidad", "Lugar", "Fecha de la orden"};
        String[] v = {orden.numero(), orden.parte().numero() + " · " + orden.parte().categoria().nombre + " · "
                + MES_ANIO.format(orden.parte().periodo()), orden.parte().codigoEntidad() + " – " + orden.parte().entidad(),
                orden.lugar(), Formato.fecha(orden.fechaOrden())};
        JPanel p = new JPanel(new GridLayout(2, t.length, 10, 2));
        for (String x : t) {
            JLabel l = new JLabel(x);
            l.setFont(l.getFont().deriveFont(Font.PLAIN, 11f));
            p.add(l);
        }
        for (String x : v) {
            JTextField f = new JTextField(x, 8);
            f.setEditable(false);
            f.setCaretPosition(0);
            p.add(f);
        }
        return p;
    }

    private DocumentListener limpiar(String id) {
        return new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { form.limpiar(id); }
            public void removeUpdate(DocumentEvent e) { form.limpiar(id); }
            public void changedUpdate(DocumentEvent e) { form.limpiar(id); }
        };
    }

    /** Pasos 30-31: 2.08 si firmó; 2.09 si se negó. */
    private void alElegirFirma() {
        form.limpiar("2.07");
        String f = firmaElegida();
        form.visible("2.08", "Firmo".equals(f));
        form.visible("2.09", "Se nego".equals(f));
        revalidate();
    }

    private String firmaElegida() {
        return firma.getSelectedItem() instanceof Concepto c ? c.codigo() : null;
    }

    private static String numero(BigDecimal v) {
        return v.stripTrailingZeros().toPlainString().replace('.', ',');
    }

    /** Pasos 17 a 22, al cambiar una celda de 2.03. */
    private void alEditar(TableModelEvent e) {
        int f = e.getFirstRow(), c = e.getColumn();
        if (f < 0 || f >= parcelas.size() || c == DIF || c == TableModelEvent.ALL_COLUMNS) {
            return;
        }
        form.limpiar("2.03");
        if (c == METODO) marcas[f][1] = false;
        if (c == OBSERVACION) marcas[f][2] = false;
        if (c != MEDIDA) {
            tabla.repaint();
            return;
        }
        String texto = (String) mediciones.getValueAt(f, MEDIDA);
        BigDecimal m = CtrlRegistrarActa.medida(texto);
        marcas[f][0] = !Formato.texto(texto).isEmpty() && m == null;                         // paso 17: VR-02
        if (marcas[f][0]) form.marcar("2.03", Mensajes.texto("MSG-10-05"));
        BigDecimal dif = m == null ? null : CtrlRegistrarActa.difPct(parcelas.get(f).declarada(), m);
        mediciones.setValueAt(m == null ? "" : dif == null ? "n/a" : Formato.decimal(dif, 2), f, DIF);  // paso 18
        String propuesto = CtrlRegistrarActa.resultadoPropuesto(filas());                     // paso 22
        if (propuesto != null) resultado.setSelectedItem(propuesto);
        avisoMayor();
        tabla.repaint();
        if (dif != null && dif.abs().compareTo(ctrl.tolerancia()) > 0) {                     // paso 20: VEN-10-04
            String parcela = parcelas.get(f).nombre();
            SwingUtilities.invokeLater(() -> Dialogos.ven(this, "VEN-10-04", "MSG-10-08", new String[] {"Entendido"},
                    "nombre", parcela, "x", Formato.decimal(dif, 2), "t", numero(ctrl.tolerancia())));
        }
    }

    /** Paso 21: aviso MSG-10-26 si alguna diferencia supera TOL_AJUSTE_MAYOR_PCT. */
    private void avisoMayor() {
        boolean mayor = false;
        for (Medicion x : filas()) {
            BigDecimal m = CtrlRegistrarActa.medida(x.medida());
            BigDecimal d = m == null ? null : CtrlRegistrarActa.difPct(x.parcela().declarada(), m);
            mayor |= d != null && d.abs().compareTo(ctrl.toleranciaMayor()) > 0;
        }
        avisoMayor.setText(mayor ? Mensajes.texto("MSG-10-26", "x", numero(ctrl.toleranciaMayor())) : " ");
    }

    private List<Medicion> filas() {
        List<Medicion> r = new ArrayList<>();
        for (int i = 0; i < parcelas.size(); i++) {
            Object metodo = mediciones.getValueAt(i, METODO);
            r.add(new Medicion(parcelas.get(i), (String) mediciones.getValueAt(i, MEDIDA),
                    metodo instanceof Concepto c ? c.codigo() : null, (String) mediciones.getValueAt(i, OBSERVACION)));
        }
        return r;
    }

    private String resultadoElegido() {
        return resultado.getSelectedIndex() > 0 ? (String) resultado.getSelectedItem() : null;
    }

    /** Pasos 37 a 58. */
    private void cerrar() {
        if (tabla.isEditing()) tabla.getCellEditor().stopCellEditing();
        List<Medicion> filas = filas();
        String f = firmaElegida();
        Errores e = CtrlRegistrarActa.validar(fecha.getText(), orden.fechaOrden(), LocalDate.now(), filas, resultadoElegido(),
                declaracion.isSelected(), nombre.getText(), cargo.getText(), f, actaFirmada.adjuntos(), constancia.getText());
        form.mostrar(e);
        marcas = e.tiene("2.03") ? CtrlRegistrarActa.celdasConError(filas) : new boolean[parcelas.size()][3];
        tabla.repaint();
        mostrarAviso(avisoError, e.hay() ? "Corrija los campos marcados." : null, true);    // paso 39, estado 3
        if (e.hay()) {
            return;
        }
        CtrlRegistrarActa.Apertura actual = conReintento("VEN-10-08", "MSG-10-23", () -> ctrl.abrir(orden));
        if (actual == null) {
            return;
        }
        if (actual.estadoActual() != null) {                                                 // paso 40, CA-10
            Dialogos.aceptar(this, "VEN-10-06", "MSG-10-22", "orden", orden.numero(), "estado", actual.estadoActual());
            volverALista();
            return;
        }
        if (Dialogos.ven(this, "VEN-10-01", "MSG-10-18", new String[] {"Sí, cerrar acta", "No"}, "orden", orden.numero()) != 0) {
            return;                                                                           // pasos 42-43
        }
        LocalDate realizada = Formato.fecha(fecha.getText());
        Adjunto archivo = actaFirmada.adjuntos().isEmpty() ? null : actaFirmada.adjuntos().get(0);
        CtrlRegistrarActa.Cerrada r = conReintento("VEN-10-08", "MSG-10-23", () -> ctrl.cerrar(apertura, realizada, filas,
                resultadoElegido(), nombre.getText(), cargo.getText(), f, archivo, constancia.getText()));
        if (r == null) {
            return;                                                                           // CA-13: conserva lo escrito
        }
        if (r.estadoActual() != null) {
            Dialogos.aceptar(this, "VEN-10-06", "MSG-10-22", "orden", orden.numero(), "estado", r.estadoActual());
        } else if (r.constancia() == null) {                                                 // paso 54: firmó
            if (Dialogos.ven(this, "VEN-10-02", "MSG-10-19", new String[] {"Descargar acta", "Aceptar"},
                    "número de acta", r.acta(), "orden", orden.numero(), "número", orden.parte().numero()) == 0) {
                Archivos.guardar(this, r.archivoActa(), r.pdfActa());
            }
        } else {                                                                              // se negó: MSG-10-20
            String texto = Mensajes.texto("MSG-10-20", "número de acta", r.acta())
                    .replaceFirst(Pattern.quote("{número}"), Matcher.quoteReplacement(r.constancia()))
                    .replace("{número}", orden.parte().numero());
            while (Dialogos.texto(this, "VEN-10-03", Mensajes.tipo("MSG-10-20"), texto,
                    new String[] {"Descargar constancia", "Aceptar"}) == 0) {
                Archivos.guardar(this, r.archivoConstancia(), r.pdfConstancia());
            }
        }
        volverALista();                                                                       // pasos 57-58
    }

    private void volverALista() {
        lista.recargar();
        ventana.mostrar(lista);
    }

    private boolean hayDatos() {
        if (tabla.isEditing()) tabla.getCellEditor().stopCellEditing();
        boolean medido = filas().stream().anyMatch(x -> !Formato.texto(x.medida()).isEmpty() || x.metodo() != null
                || !Formato.texto(x.observacion()).isEmpty());
        return medido || !fecha.getText().equals(hoyTexto) || resultadoElegido() != null || declaracion.isSelected()
                || !Formato.texto(nombre.getText()).isEmpty() || !Formato.texto(cargo.getText()).isEmpty()
                || firmaElegida() != null || !actaFirmada.adjuntos().isEmpty() || !Formato.texto(constancia.getText()).isEmpty();
    }

    /** Pasos 64-65 (CA-11). */
    @Override
    public boolean puedeSalir() {
        return !hayDatos() || Dialogos.ven(this, "VEN-10-05", "MSG-10-21", new String[] {"Salir", "Seguir editando"}) == 0;
    }

    /** Celdas de 2.03: números a la derecha, celdas con error en rojo y la observación obligatoria señalada. */
    private class Celda extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int f, int c) {
            Object valor = v;
            boolean obligatoria = c == OBSERVACION && Formato.texto((String) v).isEmpty()
                    && f < parcelas.size() && filas().get(f).observacionObligatoria();
            if (obligatoria) valor = "Obligatoria (20 a 300 caracteres)";
            Component x = super.getTableCellRendererComponent(t, valor, sel, foco, f, c);
            setHorizontalAlignment(c == DECLARADA || c == MEDIDA || c == DIF ? RIGHT : LEFT);
            int i = c == MEDIDA ? 0 : c == METODO ? 1 : c == OBSERVACION ? 2 : -1;
            boolean error = i >= 0 && f < marcas.length && marcas[f][i];
            if (!sel) x.setBackground(error ? FONDO_ERROR : Color.WHITE);
            x.setForeground(obligatoria ? Color.GRAY : Color.BLACK);
            x.setFont(obligatoria ? x.getFont().deriveFont(Font.ITALIC) : x.getFont().deriveFont(Font.PLAIN));
            return x;
        }
    }

    @Override
    public Pantalla llamador() {
        return lista;
    }

    @Override
    public String cus() {
        return "10";
    }

    @Override
    public String titulo() {
        return "Acta de inspección en campo — " + orden.numero();
    }

    @Override
    public JButton botonPorDefecto() {
        return cerrar;
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-10-07", "MSG-10-24", "Ir a inicio de sesión"};
    }
}
