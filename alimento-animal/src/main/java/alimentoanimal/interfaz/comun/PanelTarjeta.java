package alimentoanimal.interfaz.comun;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

/** Tarjeta blanca de esquinas redondeadas con borde suave y una franja verde arriba (pantallas de acceso). */
public class PanelTarjeta extends JPanel {

    public PanelTarjeta() {
        this(new BorderLayout());
    }

    public PanelTarjeta(LayoutManager layout) {
        super(layout);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(30, 36, 26, 36));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth() - 1, h = getHeight() - 1;
        g2.setColor(new Color(0, 0, 0, 18));                         // sombra
        g2.fillRoundRect(2, 4, w - 2, h - 3, 18, 18);
        g2.setColor(Color.WHITE);
        g2.fillRoundRect(0, 0, w, h, 18, 18);
        g2.setColor(Estilo.BORDE);
        g2.drawRoundRect(0, 0, w, h, 18, 18);
        g2.setColor(Estilo.VERDE);                                   // franja superior
        g2.setClip(0, 0, w + 1, 6);
        g2.fillRoundRect(0, 0, w + 1, 18, 18, 18);
        g2.dispose();
        super.paintComponent(g);
    }
}
