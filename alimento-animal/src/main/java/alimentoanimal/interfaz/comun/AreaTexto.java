package alimentoanimal.interfaz.comun;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;

/**
 * Texto libre de varias líneas con texto de ayuda y contador de caracteres (observaciones de CUS-07 y
 * CUS-08). El contador solo informa: la longitud se valida al pulsar el botón de guardar.
 */
public class AreaTexto extends JTextArea {

    private final String ayuda;
    private final int maximo;

    public AreaTexto(String ayuda, int filas, int maximo) {
        super(filas, 40);
        this.ayuda = ayuda;
        this.maximo = maximo;
        setLineWrap(true);
        setWrapStyleWord(true);
    }

    /** El área con su barra de desplazamiento y el contador debajo, para colocarla en un formulario. */
    public JPanel conContador() {
        return Contador.de(this, new JScrollPane(this), maximo);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (ayuda != null && getText().isEmpty() && !hasFocus()) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(new Color(0x8A, 0x8A, 0x8A));
            Insets i = getInsets();
            g2.drawString(ayuda, i.left + 2, i.top + g2.getFontMetrics().getAscent());
            g2.dispose();
        }
    }
}
