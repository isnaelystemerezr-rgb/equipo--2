package alimentoanimal.interfaz.comun;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Rectangle;

/**
 * Contenido de una pantalla larga dentro de un JScrollPane: se desplaza en vertical y se ajusta al ancho
 * de la ventana, con el contenido arriba. Si la ventana es más angosta que el contenido, aparece la barra
 * horizontal (así el formulario no se encoge a su tamaño mínimo).
 */
public class PanelDesplazable extends JPanel implements Scrollable {

    public PanelDesplazable(JComponent contenido) {
        super(new BorderLayout());
        add(contenido, BorderLayout.NORTH);
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientacion, int direccion) {
        return 16;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int orientacion, int direccion) {
        return visible.height - 32;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return getParent() instanceof JViewport v && v.getWidth() >= getPreferredSize().width;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }
}
