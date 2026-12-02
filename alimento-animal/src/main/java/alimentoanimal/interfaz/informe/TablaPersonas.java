package alimentoanimal.interfaz.informe;

import alimentoanimal.entidad.Concepto;
import alimentoanimal.entidad.Convocatoria;
import alimentoanimal.entidad.Listas;

import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Tabla repetible de personas: «Expertos convocados» (15.05: nombre, especialidad, institución) y «Asistentes»
 * (16.03: nombre, especialidad, firmó). Las filas se agregan y se quitan con los botones de debajo.
 */
class TablaPersonas extends JPanel {

    private final boolean asistentes;
    private final DefaultTableModel modelo;
    private final JTable tabla;

    TablaPersonas(boolean asistentes, String agregarTexto, Runnable alCambiar) {
        super(new BorderLayout(0, 4));
        this.asistentes = asistentes;
        modelo = new DefaultTableModel(new String[] {"Nombre", "Especialidad", asistentes ? "Firmó" : "Institución"}, 0) {
            @Override
            public Class<?> getColumnClass(int c) {
                return asistentes && c == 2 ? Boolean.class : Object.class;
            }
        };
        modelo.addTableModelListener(e -> alCambiar.run());
        tabla = new JTable(modelo);
        tabla.setRowHeight(24);
        tabla.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        tabla.getColumnModel().getColumn(1).setCellEditor(new DefaultCellEditor(
                new JComboBox<>(Listas.ESPECIALIDADES.toArray(new Concepto[0]))));
        tabla.getColumnModel().getColumn(0).setPreferredWidth(240);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(170);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(asistentes ? 70 : 260);
        JScrollPane s = new JScrollPane(tabla);
        s.setPreferredSize(new Dimension(680, 24 * 5 + 28));
        JButton agregar = new JButton(agregarTexto);
        agregar.addActionListener(e -> modelo.addRow(new Object[] {"", null, asistentes ? Boolean.FALSE : ""}));
        JButton quitar = new JButton("Quitar");
        quitar.addActionListener(e -> {
            int f = tabla.getSelectedRow();
            if (tabla.isEditing()) tabla.getCellEditor().stopCellEditing();
            if (f >= 0) modelo.removeRow(f);
        });
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        botones.add(agregar);
        botones.add(quitar);
        add(s, BorderLayout.CENTER);
        add(botones, BorderLayout.SOUTH);
    }

    JTable tabla() {
        return tabla;
    }

    /** Las filas como participantes (especialidad = código de la base, o null si no se eligió). */
    List<Convocatoria.Participante> filas() {
        if (tabla.isEditing()) tabla.getCellEditor().stopCellEditing();
        List<Convocatoria.Participante> r = new ArrayList<>();
        for (int f = 0; f < modelo.getRowCount(); f++) {
            Object esp = modelo.getValueAt(f, 1);
            String codigo = esp instanceof Concepto c ? c.codigo() : null;
            String nombre = String.valueOf(modelo.getValueAt(f, 0) == null ? "" : modelo.getValueAt(f, 0));
            if (asistentes) {
                r.add(new Convocatoria.Participante(nombre, codigo, null, true, Boolean.TRUE.equals(modelo.getValueAt(f, 2))));
            } else {
                r.add(new Convocatoria.Participante(nombre, codigo, String.valueOf(modelo.getValueAt(f, 2) == null ? ""
                        : modelo.getValueAt(f, 2)), false, false));
            }
        }
        return r;
    }

    boolean vacia() {
        return modelo.getRowCount() == 0;
    }

    void limpiar() {
        modelo.setRowCount(0);
    }

    /** Para las capturas y pruebas de pantalla: agrega una fila ya escrita. */
    void agregar(String nombre, String especialidad, Object tercera) {
        Concepto c = Listas.ESPECIALIDADES.stream().filter(x -> x.codigo().equals(especialidad)).findFirst().orElse(null);
        modelo.addRow(new Object[] {nombre, c, tercera});
    }
}
