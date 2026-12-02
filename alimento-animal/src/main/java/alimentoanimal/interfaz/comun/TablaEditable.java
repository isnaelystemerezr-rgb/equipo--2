package alimentoanimal.interfaz.comun;

import alimentoanimal.entidad.Concepto;

import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Tabla repetible: la primera columna es una lista cerrada y las demás se escriben (números o texto).
 * Empieza con una fila vacía y tiene «Agregar fila» y «Quitar fila». No admite elegir en dos filas la
 * misma opción, salvo las que {@code repetible} acepte: avisa con {@code repetido}. Se usa en los
 * formularios del parte (2.01, 2.02, 3.01, con MSG-01-12) y en los señalamientos (CUS-03, 1.03).
 */
public class TablaEditable extends JPanel {

    private final DefaultTableModel modelo;
    private final JTable tabla;
    private final int maxFilas;
    private final Runnable alLlegarAlMaximo;

    /** Conceptos del parte con columnas numéricas; tantas filas como conceptos y ninguno repetido. */
    public TablaEditable(List<Concepto> conceptos, String columnaConcepto, String[] columnasNumero, boolean[] decimales,
                         Consumer<String> repetido) {
        this(conceptos, columnaConcepto, columnasNumero, numericos(decimales), conceptos.size(), x -> false, repetido, () -> {});
    }

    private static CampoTexto[] numericos(boolean[] decimales) {
        CampoTexto[] e = new CampoTexto[decimales.length];
        for (int i = 0; i < e.length; i++) e[i] = CampoTexto.numero(decimales[i] ? 10 : 6, decimales[i]);
        return e;
    }

    /**
     * @param editores        el campo con que se escribe cada columna después de la primera
     * @param alLlegarAlMaximo se ejecuta si se pide otra fila con {@code maxFilas} ya agregadas
     */
    public TablaEditable(List<?> opciones, String columnaOpcion, String[] columnasEscritas, CampoTexto[] editores,
                         int maxFilas, Predicate<Object> repetible, Consumer<String> repetido, Runnable alLlegarAlMaximo) {
        super(new BorderLayout(0, 4));
        this.maxFilas = maxFilas;
        this.alLlegarAlMaximo = alLlegarAlMaximo;
        String[] columnas = new String[columnasEscritas.length + 1];
        columnas[0] = columnaOpcion;
        System.arraycopy(columnasEscritas, 0, columnas, 1, columnasEscritas.length);
        modelo = new DefaultTableModel(columnas, 0) {
            @Override
            public void setValueAt(Object valor, int fila, int columna) {
                if (columna == 0 && valor != null && !repetible.test(valor)) {
                    for (int i = 0; i < getRowCount(); i++) {
                        if (i != fila && valor.equals(getValueAt(i, 0))) {
                            repetido.accept(valor.toString());     // no se repite la opción
                            return;
                        }
                    }
                }
                super.setValueAt(valor, fila, columna);
            }
        };
        tabla = new JTable(modelo);
        tabla.setRowHeight(26);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        JComboBox<Object> lista = new JComboBox<>(opciones.toArray());
        tabla.getColumnModel().getColumn(0).setCellEditor(new DefaultCellEditor(lista));
        for (int i = 0; i < editores.length; i++) {
            tabla.getColumnModel().getColumn(i + 1).setCellEditor(new DefaultCellEditor(editores[i]));
        }
        agregarFila();

        JButton agregar = new JButton("Agregar fila");
        agregar.addActionListener(e -> agregarFila());
        JButton quitar = new JButton("Quitar fila");
        quitar.addActionListener(e -> {
            terminarEdicion();
            int f = tabla.getSelectedRow();
            if (f >= 0 && modelo.getRowCount() > 1) {
                modelo.removeRow(f);
            }
        });
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setPreferredSize(new Dimension(420, 26 * 4 + 24));
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        botones.add(agregar);
        botones.add(quitar);
        add(scroll, BorderLayout.CENTER);
        add(botones, BorderLayout.SOUTH);
    }

    public JTable tabla() {
        return tabla;
    }

    private void agregarFila() {
        terminarEdicion();
        if (modelo.getRowCount() < maxFilas) {
            modelo.addRow(new Object[modelo.getColumnCount()]);
        } else {
            alLlegarAlMaximo.run();
        }
    }

    public void terminarEdicion() {
        if (tabla.isEditing()) {
            tabla.getCellEditor().stopCellEditing();
        }
    }

    /** Filas con la opción elegida (el código si es un concepto; "" si no se eligió) y el texto de cada columna. */
    public List<String[]> filas() {
        terminarEdicion();
        List<String[]> r = new ArrayList<>();
        for (int i = 0; i < modelo.getRowCount(); i++) {
            String[] f = new String[modelo.getColumnCount()];
            Object c = modelo.getValueAt(i, 0);
            f[0] = c instanceof Concepto k ? k.codigo() : c == null ? "" : c.toString();
            for (int j = 1; j < f.length; j++) {
                Object v = modelo.getValueAt(i, j);
                f[j] = v == null ? "" : v.toString();
            }
            r.add(f);
        }
        return r;
    }
}
