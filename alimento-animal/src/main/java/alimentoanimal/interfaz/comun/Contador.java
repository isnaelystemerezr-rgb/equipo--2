package alimentoanimal.interfaz.comun;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;
import java.awt.BorderLayout;
import java.awt.Font;

/**
 * Contador de caracteres bajo un campo de texto (p. ej. CUS-07 paso 7, CUS-09 pasos 7 y 11). Solo informa:
 * cuenta el texto sin espacios al principio ni al final, igual que las validaciones de longitud.
 */
public final class Contador {

    private Contador() {}

    /** El campo ({@code visible} es lo que se ve: el propio campo o su barra de desplazamiento) con el contador. */
    public static JPanel de(JTextComponent campo, JComponent visible, int maximo) {
        JLabel contador = new JLabel();
        contador.setFont(contador.getFont().deriveFont(Font.PLAIN, 11f));
        Runnable contar = () -> contador.setText(Formato.texto(campo.getText()).length() + " de " + maximo + " caracteres");
        campo.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { contar.run(); }
            public void removeUpdate(DocumentEvent e) { contar.run(); }
            public void changedUpdate(DocumentEvent e) { contar.run(); }
        });
        contar.run();
        JPanel p = new JPanel(new BorderLayout(0, 2));
        p.setOpaque(false);
        p.add(visible, BorderLayout.CENTER);
        p.add(contador, BorderLayout.SOUTH);
        return p;
    }
}
