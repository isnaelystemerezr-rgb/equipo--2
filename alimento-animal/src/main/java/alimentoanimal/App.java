package alimentoanimal;

import alimentoanimal.app.Configuracion;
import alimentoanimal.app.Sesion;
import alimentoanimal.app.VentanaPrincipal;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.nio.file.Path;

/** Arranque de la aplicación de escritorio del Programa Alimento Animal. */
public final class App {

    private App() {}

    public static void main(String[] args) {
        Path archivo = Path.of(System.getProperty("config", "config.properties"));
        try {
            Configuracion.cargar(archivo);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "No se encontró la configuración de la instalación: "
                    + archivo.toAbsolutePath(), "Programa Alimento Animal", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignorada) {
            // se usa el aspecto por defecto de Java
        }
        SwingUtilities.invokeLater(() -> {
            VentanaPrincipal ventana = new VentanaPrincipal();
            Sesion.instalar(ventana);
            ventana.irAlAccesoDelSistema();
            ventana.setVisible(true);
        });
    }
}
