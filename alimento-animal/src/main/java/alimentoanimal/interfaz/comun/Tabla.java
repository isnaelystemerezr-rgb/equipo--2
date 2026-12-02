package alimentoanimal.interfaz.comun;

import javax.swing.JTable;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.util.List;

/** Tabla de solo lectura con selección única, para las listas de las pantallas. */
public class Tabla extends JTable {

    private final DefaultTableModel modelo;
    private String textoVacio;

    public Tabla(String... columnas) {
        modelo = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
        setModel(modelo);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setRowHeight(24);
        getTableHeader().setReorderingAllowed(false);
        setFillsViewportHeight(true);
    }

    public void filas(List<Object[]> filas) {
        modelo.setRowCount(0);
        filas.forEach(modelo::addRow);
    }

    /** Texto que se ve dentro de la tabla cuando no tiene filas (p. ej. «No hay objeciones vencidas.»). */
    public void textoVacio(String texto) {
        textoVacio = texto;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (textoVacio != null && getRowCount() == 0) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(new Color(0x70, 0x70, 0x70));
            int ancho = g2.getFontMetrics().stringWidth(textoVacio);
            g2.drawString(textoVacio, Math.max(8, (getWidth() - ancho) / 2), 28);
            g2.dispose();
        }
    }

    public void anchos(int... anchos) {
        for (int i = 0; i < anchos.length; i++) {
            getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }
    }
}
