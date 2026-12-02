package alimentoanimal.interfaz.autenticacion;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.entidad.Rol;
import alimentoanimal.interfaz.comun.Estilo;
import alimentoanimal.interfaz.comun.PanelTarjeta;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;

/**
 * Punto de entrada del sistema: el paso 1 de CUS-32 y de CUS-33 («abre el sistema y elige la opción
 * Autenticar especialista / Autenticar coordinador»). La especificación lo describe como la dirección
 * de acceso del sistema; en la aplicación de escritorio es esta primera pantalla.
 */
public class PntAccesoSistema extends Pantalla {

    private final JButton especialista;

    public PntAccesoSistema(VentanaPrincipal ventana) {
        super(ventana);
        PanelTarjeta tarjeta = new PanelTarjeta();
        JPanel columna = new JPanel();
        columna.setOpaque(false);
        columna.setLayout(new BoxLayout(columna, BoxLayout.Y_AXIS));

        ImageIcon logo = Estilo.logo(96);
        if (logo != null) {
            columna.add(centrado(new JLabel(logo)));
            columna.add(Box.createVerticalStrut(14));
        }
        JLabel nombre = new JLabel("Programa Alimento Animal");
        nombre.setFont(nombre.getFont().deriveFont(Font.BOLD, 24f));
        nombre.setForeground(Estilo.VERDE);
        JLabel delegacion = new JLabel("Delegación Provincial de la Agricultura · Pinar del Río");
        delegacion.setForeground(Estilo.TEXTO_SUAVE);
        delegacion.setFont(delegacion.getFont().deriveFont(13f));
        columna.add(centrado(nombre));
        columna.add(Box.createVerticalStrut(4));
        columna.add(centrado(delegacion));
        columna.add(Box.createVerticalStrut(20));
        JSeparator linea = new JSeparator();
        linea.setForeground(Estilo.BORDE);
        linea.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        columna.add(linea);
        columna.add(Box.createVerticalStrut(18));
        JLabel pregunta = new JLabel("¿Con qué acceso desea entrar?");
        pregunta.setForeground(Estilo.TEXTO);
        pregunta.setFont(pregunta.getFont().deriveFont(Font.BOLD, 13f));
        columna.add(centrado(pregunta));
        columna.add(Box.createVerticalStrut(12));

        especialista = acceso("especialista", "Autenticar especialista",
                "Registro, verificación e inspección de partes primarios", true);
        especialista.addActionListener(e -> ventana.irAInicioSesion(Rol.ESPECIALISTA));
        JButton coordinador = acceso("coordinador", "Autenticar coordinador",
                "Informe provincial, CTA, entidades y parámetros", false);
        coordinador.addActionListener(e -> ventana.irAInicioSesion(Rol.COORDINADOR));
        JPanel botones = new JPanel(new GridLayout(0, 1, 0, 10));
        botones.setOpaque(false);
        botones.add(especialista);
        botones.add(coordinador);
        botones.setAlignmentX(Component.CENTER_ALIGNMENT);
        columna.add(botones);

        columna.add(Box.createVerticalStrut(20));
        JLabel pie = new JLabel("Ministerio de la Agricultura · República de Cuba");
        pie.setForeground(Estilo.TEXTO_SUAVE);
        pie.setFont(pie.getFont().deriveFont(11f));
        columna.add(centrado(pie));

        tarjeta.add(columna);
        tarjeta.setPreferredSize(new Dimension(500, tarjeta.getPreferredSize().height));
        JPanel centro = new JPanel(new GridBagLayout());
        centro.add(tarjeta);
        add(centro);
    }

    @Override
    public void addNotify() {
        super.addNotify();
        SwingUtilities.invokeLater(especialista::requestFocusInWindow);
    }

    /** Botón grande de un acceso: el texto del caso de uso y, debajo, para qué sirve. */
    private static JButton acceso(String id, String titulo, String detalle, boolean destacado) {
        JButton b = boton(id, "<html><div style='text-align:center'><b style='font-size:12pt'>" + titulo
                + "</b><br><span style='font-size:9pt'>" + detalle + "</span></div></html>", destacado);
        b.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));
        b.getAccessibleContext().setAccessibleName(titulo);
        return b;
    }

    private static JComponent centrado(JComponent c) {
        c.setAlignmentX(Component.CENTER_ALIGNMENT);
        return c;
    }

    @Override
    public String cus() {
        return "32";
    }

    @Override
    public String titulo() {
        return "Programa Alimento Animal";
    }
}
