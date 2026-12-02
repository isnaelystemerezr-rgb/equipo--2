package alimentoanimal.interfaz.comun;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Botón de las pantallas: el destacado va relleno de verde y el resto con borde verde.
 * Cambia de tono al pasar el ratón y muestra un anillo cuando tiene el foco del teclado.
 */
public class Boton extends JButton {

    private final boolean destacado;
    private boolean encima;

    public Boton(String texto, boolean destacado) {
        super(texto);
        this.destacado = destacado;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(getFont().deriveFont(destacado ? Font.BOLD : Font.PLAIN, 13f));
        setForeground(destacado ? Color.WHITE : Estilo.VERDE);
        setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                encima = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                encima = false;
                repaint();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        boolean pulsado = getModel().isPressed() && getModel().isArmed();
        if (isFocusOwner()) {
            g2.setColor(Estilo.VERDE_FOCO);
            g2.fillRoundRect(0, 0, w, h, 12, 12);
        }
        if (!isEnabled()) {
            g2.setColor(Estilo.DESACTIVADO);
            g2.fillRoundRect(2, 2, w - 4, h - 4, 8, 8);
        } else if (destacado) {
            g2.setColor(pulsado ? Estilo.VERDE_OSCURO : encima ? Estilo.VERDE_HOVER : Estilo.VERDE);
            g2.fillRoundRect(2, 2, w - 4, h - 4, 8, 8);
        } else {
            g2.setColor(pulsado ? Estilo.VERDE_CLARO.darker() : encima ? Estilo.VERDE_CLARO : Color.WHITE);
            g2.fillRoundRect(2, 2, w - 4, h - 4, 8, 8);
            g2.setColor(encima ? Estilo.VERDE : Estilo.BORDE.darker());
            g2.drawRoundRect(2, 2, w - 5, h - 5, 8, 8);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
