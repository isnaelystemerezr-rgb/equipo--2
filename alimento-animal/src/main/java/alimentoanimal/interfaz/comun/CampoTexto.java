package alimentoanimal.interfaz.comun;

import javax.swing.JTextField;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;

/**
 * Campo de texto con texto de ayuda (p. ej. «código o nombre», «dd/mm/aaaa») y longitud máxima.
 * En los campos decimales convierte el punto en coma al escribir o pegar (sección 2.1).
 */
public class CampoTexto extends JTextField {

    private final String ayuda;

    public CampoTexto(String ayuda, int maximo) {
        this(ayuda, maximo, false);
    }

    public CampoTexto(String ayuda, int maximo, boolean decimal) {
        this(ayuda, maximo, decimal, null);
    }

    /** Campo numérico: solo admite dígitos (y la coma si es decimal); no deja escribir letras (CUS-01, paso 24). */
    public static CampoTexto numero(int maximo, boolean decimal) {
        CampoTexto c = new CampoTexto(null, maximo, decimal, decimal ? "[0-9,]" : "[0-9]");
        c.setColumns(10);
        c.setHorizontalAlignment(RIGHT);
        return c;
    }

    /** Campo que solo admite los caracteres de {@code permitidos} (una clase de caracteres, p. ej. «[A-Za-z0-9/-]»). */
    public static CampoTexto conCaracteres(String ayuda, int maximo, String permitidos) {
        return new CampoTexto(ayuda, maximo, false, permitidos);
    }

    private CampoTexto(String ayuda, int maximo, boolean decimal, String permitidos) {
        super(20);
        this.ayuda = ayuda;
        ((AbstractDocument) getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String s, AttributeSet a)
                    throws BadLocationException {
                replace(fb, offset, 0, s, a);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String s, AttributeSet a)
                    throws BadLocationException {
                if (s == null) {
                    return;
                }
                if (decimal) {
                    s = s.replace('.', ',');
                }
                if (permitidos != null) {
                    s = s.codePoints().filter(c -> new String(Character.toChars(c)).matches(permitidos))
                            .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append).toString();
                }
                int libre = maximo - (fb.getDocument().getLength() - length);
                if (libre > 0) {
                    fb.replace(offset, length, s.length() > libre ? s.substring(0, libre) : s, a);
                }
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (ayuda != null && getText().isEmpty() && !hasFocus()) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(new Color(0x8A, 0x8A, 0x8A));
            Insets i = getInsets();
            g2.drawString(ayuda, i.left + 2, (getHeight() + g2.getFontMetrics().getAscent()) / 2 - 2);
            g2.dispose();
        }
    }
}
