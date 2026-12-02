package alimentoanimal.interfaz.comun;

import javax.swing.ImageIcon;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Image;
import java.awt.Window;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Descargar (guardar en la PC) y ver archivos: comprobantes, constancias y adjuntos. */
public final class Archivos {

    private Archivos() {}

    /** Pide dónde guardar, con el nombre propuesto, y escribe el archivo. Devuelve false si se cancela. */
    public static boolean guardar(Component padre, String nombre, byte[] contenido) {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(nombre));
        if (fc.showSaveDialog(padre) != JFileChooser.APPROVE_OPTION) {
            return false;
        }
        try {
            Files.write(fc.getSelectedFile().toPath(), contenido);
            return true;
        } catch (IOException e) {
            JOptionPane.showMessageDialog(padre, "No se pudo guardar el archivo en la carpeta elegida: " + e.getMessage(),
                    "Descargar", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    /**
     * Vista previa (paso 16 de CUS-02): las imágenes se muestran en una ventana; los PDF se abren con el
     * visor de la PC; los XLSX se descargan. No modifica nada.
     */
    public static void ver(Component padre, String nombre, String extension, byte[] contenido) {
        if (extension.equals("JPG") || extension.equals("PNG")) {
            ImageIcon icono = new ImageIcon(contenido);
            Image img = icono.getImage();
            int ancho = Math.min(icono.getIconWidth(), 900);
            if (ancho > 0 && ancho < icono.getIconWidth()) {
                img = img.getScaledInstance(ancho, -1, Image.SCALE_SMOOTH);
            }
            Window w = SwingUtilities.getWindowAncestor(padre);
            JDialog d = new JDialog(w, nombre, JDialog.ModalityType.APPLICATION_MODAL);
            d.add(new JScrollPane(new JLabel(new ImageIcon(img))));
            d.setSize(Math.min(ancho + 40, 940), 640);
            d.setLocationRelativeTo(padre);
            d.setVisible(true);
        } else if (extension.equals("PDF") && Desktop.isDesktopSupported()
                && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            try {
                Path tmp = Files.createTempFile("paa-", "-" + nombre);
                Files.write(tmp, contenido);
                tmp.toFile().deleteOnExit();
                Desktop.getDesktop().open(tmp.toFile());
            } catch (IOException e) {
                guardar(padre, nombre, contenido);
            }
        } else {
            guardar(padre, nombre, contenido);
        }
    }
}
