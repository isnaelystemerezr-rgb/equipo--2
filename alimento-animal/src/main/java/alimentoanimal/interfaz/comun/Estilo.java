package alimentoanimal.interfaz.comun;

import javax.swing.ImageIcon;
import java.awt.Color;
import java.awt.Image;
import java.net.URL;

/** Colores e imágenes comunes de la interfaz (verde institucional de la barra superior). */
public final class Estilo {

    public static final Color VERDE = new Color(0x1F, 0x4D, 0x3A);
    public static final Color VERDE_HOVER = new Color(0x2A, 0x66, 0x4E);
    public static final Color VERDE_OSCURO = new Color(0x16, 0x3A, 0x2B);
    public static final Color VERDE_CLARO = new Color(0xE7, 0xF1, 0xEB);
    public static final Color VERDE_FOCO = new Color(0x6F, 0xB0, 0x8C);
    public static final Color BORDE = new Color(0xD3, 0xDB, 0xD6);
    public static final Color TEXTO = new Color(0x1E, 0x2B, 0x24);
    public static final Color TEXTO_SUAVE = new Color(0x5F, 0x6B, 0x65);
    public static final Color DESACTIVADO = new Color(0xE4, 0xE7, 0xE5);

    private Estilo() {}

    /** Logo del Ministerio de la Agricultura escalado a la altura pedida, o null si falta el archivo. */
    public static ImageIcon logo(int alto) {
        URL url = Estilo.class.getResource("/alimentoanimal/logo-minag.png");
        if (url == null) {
            return null;
        }
        ImageIcon original = new ImageIcon(url);
        int ancho = original.getIconWidth() * alto / original.getIconHeight();
        return new ImageIcon(original.getImage().getScaledInstance(ancho, alto, Image.SCALE_SMOOTH));
    }
}
