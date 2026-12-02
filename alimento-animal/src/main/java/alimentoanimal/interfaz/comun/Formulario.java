package alimentoanimal.interfaz.comun;

import alimentoanimal.control.Errores;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Formulario de dos columnas (etiqueta y campo) con una línea de error debajo de cada campo.
 * Cada campo lleva como nombre su identificador de la especificación (p. ej. «2.02»).
 * Los errores se muestran todos a la vez, en rojo y con el campo resaltado (sección 2.2).
 */
public class Formulario extends JPanel {

    public static final Color ROJO = new Color(0xB3, 0x26, 0x1E);
    private static final Border BORDE_ERROR = BorderFactory.createLineBorder(ROJO, 2);

    private final Map<String, JComponent> campos = new LinkedHashMap<>();
    private final Map<String, JLabel> errores = new LinkedHashMap<>();
    private final Map<String, Border> bordes = new LinkedHashMap<>();
    private final Map<String, JLabel> etiquetas = new LinkedHashMap<>();
    private int fila = 0;

    public Formulario() {
        super(new GridBagLayout());
    }

    /** Agrega un campo; si el componente va dentro de un JScrollPane, se resalta el JScrollPane. */
    public <T extends JComponent> T agregar(String id, String etiqueta, T componente) {
        componente.setName(id);
        JComponent visible = componente.getParent() instanceof javax.swing.JViewport
                ? (JComponent) componente.getParent().getParent() : componente;
        return agregar(id, etiqueta, componente, visible);
    }

    public <T extends JComponent> T agregar(String id, String etiqueta, T componente, JComponent visible) {
        componente.setName(id);
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = fila;
        c.insets = new Insets(6, 0, 0, 10);
        c.anchor = GridBagConstraints.NORTHEAST;
        JLabel rotulo = new JLabel(etiqueta);
        add(rotulo, c);

        c = new GridBagConstraints();
        c.gridx = 1;
        c.gridy = fila;
        c.weightx = 1;
        c.fill = visible instanceof JScrollPane ? GridBagConstraints.BOTH : GridBagConstraints.HORIZONTAL;
        c.weighty = visible instanceof JScrollPane ? 1 : 0;
        c.insets = new Insets(4, 0, 0, 0);
        add(visible, c);

        JLabel error = new JLabel(" ");
        error.setForeground(ROJO);
        error.setFont(error.getFont().deriveFont(Font.PLAIN, 11f));
        c = new GridBagConstraints();
        c.gridx = 1;
        c.gridy = fila + 1;
        c.anchor = GridBagConstraints.WEST;
        add(error, c);

        campos.put(id, visible);
        etiquetas.put(id, rotulo);
        errores.put(id, error);
        bordes.put(id, visible.getBorder());
        fila += 2;
        return componente;
    }

    /** Muestra u oculta un campo condicional con su etiqueta y su línea de error (p. ej. 2.08 si 2.07 = Sí). */
    public void visible(String id, boolean visible) {
        campos.get(id).setVisible(visible);
        etiquetas.get(id).setVisible(visible);
        errores.get(id).setVisible(visible);
        if (!visible) {
            limpiar(id);
        }
    }

    /** Cambia la etiqueta de un campo (p. ej. para indicar que pasó a ser obligatorio). */
    public void etiqueta(String id, String texto) {
        etiquetas.get(id).setText(texto);
    }

    /** Marca un campo en rojo con su mensaje. */
    public void marcar(String id, String texto) {
        JComponent campo = campos.get(id);
        campo.setBorder(BorderFactory.createCompoundBorder(BORDE_ERROR, bordes.get(id)));
        errores.get(id).setText(texto.contains("\n") ? Dialogos.html(texto) : texto);   // varios mensajes, uno por línea
    }

    public void limpiar(String id) {
        campos.get(id).setBorder(bordes.get(id));
        errores.get(id).setText(" ");
    }

    public void limpiar() {
        campos.keySet().forEach(this::limpiar);
    }

    /** Muestra todos los errores a la vez, después de quitar los anteriores. */
    public void mostrar(Errores e) {
        limpiar();
        e.todos().forEach(this::marcar);
    }

    public boolean tieneError(String id) {
        return !errores.get(id).getText().isBlank();
    }
}
