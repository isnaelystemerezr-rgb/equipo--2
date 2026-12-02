package alimentoanimal.interfaz.comun;

import alimentoanimal.entidad.EntidadProductiva;

import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Elección de una entidad productiva: un desplegable con las entidades activas que registró el Coordinador
 * (CUS-20), con el texto «código – nombre (tipo)», y un filtro opcional por código o nombre que acorta la
 * lista. Si el filtro deja una sola entidad, la elige. Lo usan PNT-01-01 (campo del formulario) y los
 * filtros de PNT-02-01 y PNT-06-01.
 */
public class SelectorEntidad extends JPanel {

    private final String primera;
    private final CampoTexto filtro;
    private final DefaultComboBoxModel<Object> modelo = new DefaultComboBoxModel<>();
    private final JComboBox<Object> combo = new JComboBox<>(modelo);
    private final JLabel cuantas = new JLabel(" ");
    private final List<Runnable> oyentes = new ArrayList<>();
    private List<EntidadProductiva> todas = List.of();
    private EntidadProductiva elegida;
    private boolean sinResultados;
    private boolean cambiando;
    private boolean automatica;          // la entidad elegida la puso el filtro (única coincidencia), no el usuario

    /**
     * @param primera  texto de la primera opción, que no es una entidad («— Seleccione una entidad —» o «Todas»)
     * @param formulario true: filtro arriba, desplegable ancho y el total debajo (formularios);
     *                   false: filtro y desplegable en una línea (barras de filtros)
     */
    public SelectorEntidad(String primera, boolean formulario) {
        super(new BorderLayout(formulario ? 0 : 6, 4));
        this.primera = primera;
        setOpaque(false);
        filtro = new CampoTexto(formulario ? "filtrar por código o nombre (opcional)" : "filtrar…", 100);
        combo.setMaximumRowCount(12);
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                Component c = super.getListCellRendererComponent(l, v instanceof EntidadProductiva e ? texto(e) : v, i, s, f);
                if (!(v instanceof EntidadProductiva) && !s) c.setForeground(Color.GRAY);
                return c;
            }
        });
        combo.addActionListener(e -> {
            if (!cambiando) {
                automatica = false;                                   // la eligió el usuario
                cambiar(combo.getSelectedItem() instanceof EntidadProductiva x ? x : null);
            }
        });
        filtro.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filtrar(); }
            public void removeUpdate(DocumentEvent e) { filtrar(); }
            public void changedUpdate(DocumentEvent e) { filtrar(); }
        });
        if (formulario) {
            combo.setPrototypeDisplayValue("XXXXXXXX – Nombre largo de una entidad productiva (UBPC)");
            cuantas.setForeground(Color.GRAY);
            cuantas.setFont(cuantas.getFont().deriveFont(11f));
            add(filtro, BorderLayout.NORTH);
            add(combo, BorderLayout.CENTER);
            add(cuantas, BorderLayout.SOUTH);
        } else {
            filtro.setColumns(8);
            combo.setPrototypeDisplayValue("EP-00000 – Nombre de una entidad (UBPC)");
            filtro.setToolTipText("Filtra la lista de entidades por código o nombre");
            add(filtro, BorderLayout.WEST);
            add(combo, BorderLayout.CENTER);
        }
        filtrar();
    }

    /** «código – nombre (tipo)». */
    public static String texto(EntidadProductiva e) {
        return e.codigo() + " – " + e.nombre() + " (" + e.tipo() + ")";
    }

    /** Las entidades que se pueden elegir (en el orden en que se muestran). */
    public void setEntidades(List<EntidadProductiva> entidades) {
        todas = List.copyOf(entidades);
        filtrar();
    }

    /** La entidad elegida, o null si está en la primera opción. */
    public EntidadProductiva seleccionada() {
        return elegida;
    }

    /** Se avisa cada vez que cambia la entidad elegida. */
    public void alCambiar(Runnable r) {
        oyentes.add(r);
    }

    /** El desplegable, para darle el identificador del campo (setName) y el foco. */
    public JComboBox<Object> combo() {
        return combo;
    }

    /** El filtro tiene texto escrito. */
    public boolean hayFiltro() {
        return !filtro.getText().isBlank();
    }

    /** El filtro no deja ninguna entidad, o no hay entidades activas (CA-02 de CUS-01). */
    public boolean sinResultados() {
        return sinResultados;
    }

    private void filtrar() {
        String t = Formato.clave(filtro.getText());
        List<EntidadProductiva> r = t.isEmpty() ? todas : todas.stream()
                .filter(e -> Formato.clave(e.codigo()).contains(t) || Formato.clave(e.nombre()).contains(t)).toList();
        boolean antes = sinResultados;
        sinResultados = r.isEmpty();
        cambiando = true;
        modelo.removeAllElements();
        modelo.addElement(sinResultados ? "Sin resultados" : primera);
        r.forEach(modelo::addElement);
        // Se conserva la entidad que eligió el usuario si sigue en la lista; la que eligió el filtro (única
        // coincidencia) se suelta al cambiar o borrar el filtro.
        Object sel;
        if (elegida != null && !automatica && r.contains(elegida)) {
            sel = elegida;
        } else if (!t.isEmpty() && r.size() == 1) {
            sel = r.get(0);
            automatica = true;
        } else {
            sel = modelo.getElementAt(0);
            automatica = false;
        }
        modelo.setSelectedItem(sel);
        cambiando = false;
        cuantas.setText(t.isEmpty() ? todas.size() + " entidades activas"
                : r.size() + " de " + todas.size() + " entidades activas coinciden con «" + filtro.getText().trim() + "»");
        combo.setToolTipText(sinResultados && !t.isEmpty() ? "Ninguna entidad activa coincide con el filtro" : null);
        EntidadProductiva nueva = sel instanceof EntidadProductiva e ? e : null;
        if (!Objects.equals(nueva, elegida) || sinResultados != antes) {  // también si solo cambia «Sin resultados»
            elegida = nueva;
            oyentes.forEach(Runnable::run);
        }
    }

    private void cambiar(EntidadProductiva e) {
        if (Objects.equals(e, elegida)) return;
        elegida = e;
        oyentes.forEach(Runnable::run);
    }

    @Override
    public void setEnabled(boolean activo) {
        super.setEnabled(activo);
        filtro.setEnabled(activo);
        combo.setEnabled(activo);
    }
}
