package alimentoanimal.app;

import alimentoanimal.entidad.Rol;
import alimentoanimal.interfaz.autenticacion.PntAccesoSistema;
import alimentoanimal.interfaz.autenticacion.PntIniciarSesion;
import alimentoanimal.interfaz.autenticacion.PntMenuPrincipal;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Única ventana de la aplicación. Arriba muestra el título de la pantalla y, con la sesión abierta,
 * el usuario y su rol, el enlace «Inicio» (vuelve al menú PNT-32-02/33-02) y «Cerrar sesión»,
 * que la especificación ofrece desde cualquier pantalla (CUS-32/33, paso 35). Debajo, la pantalla actual.
 */
public class VentanaPrincipal extends JFrame {

    private final JPanel barra = new JPanel(new BorderLayout());
    private final JPanel derecha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
    private final JLabel titulo = new JLabel();
    private final JLabel usuario = new JLabel();
    private Pantalla actual;

    public VentanaPrincipal() {
        super("Programa Alimento Animal — Delegación Provincial de la Agricultura, Pinar del Río");
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cerrarVentana();
            }
        });

        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 16f));
        titulo.setForeground(Color.WHITE);
        usuario.setForeground(Color.WHITE);
        JButton inicio = enlace("Inicio");
        inicio.addActionListener(e -> irAlMenu());
        JButton cerrar = enlace("Cerrar sesión");
        cerrar.addActionListener(e -> Sesion.solicitarCierre());

        derecha.setOpaque(false);
        derecha.add(usuario);
        derecha.add(inicio);
        derecha.add(cerrar);
        usuario.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));
        barra.setBackground(new Color(0x1F, 0x4D, 0x3A));
        barra.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 16));
        barra.add(titulo, BorderLayout.WEST);
        barra.add(derecha, BorderLayout.EAST);
        add(barra, BorderLayout.NORTH);
        derecha.setVisible(false);

        setSize(1100, 720);
        setLocationRelativeTo(null);
    }

    /** Enlace de la barra verde: se aclara al pasar el ratón; «Cerrar sesión» lleva contorno. */
    private static JButton enlace(String texto) {
        boolean contorno = texto.startsWith("Cerrar");
        JButton b = new JButton(texto) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean activo = getModel().isRollover() || isFocusOwner();
                if (activo) {
                    g2.setColor(new Color(255, 255, 255, getModel().isPressed() ? 70 : 40));
                    g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                }
                if (contorno) {
                    g2.setColor(new Color(255, 255, 255, 150));
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setForeground(Color.WHITE);
        b.setFont(b.getFont().deriveFont(contorno ? Font.BOLD : Font.PLAIN, 12.5f));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setOpaque(false);
        b.setRolloverEnabled(true);
        b.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** Muestra una pantalla en el cuerpo de la ventana. */
    public void mostrar(Pantalla p) {
        if (actual != null) {
            if (p.llamador() != actual && actual.llamador() != p) {
                actual.alCerrar();                       // la pantalla se abandona: libera sus reservas
            }
            remove(actual);
        }
        actual = p;
        add(p, BorderLayout.CENTER);
        titulo.setText(p.titulo());
        boolean conSesion = Sesion.abierta();
        derecha.setVisible(conSesion);                 // sin sesión solo se ve el título de la pantalla
        if (conSesion) {
            usuario.setText(Sesion.nombre() + " · " + Sesion.rol().nombre);
        }
        getRootPane().setDefaultButton(p.botonPorDefecto());
        revalidate();
        repaint();
    }

    public Pantalla actual() {
        return actual;
    }

    /** Enlace «Inicio»: vuelve al menú principal del rol si la pantalla actual lo permite. */
    public void irAlMenu() {
        if (Sesion.abierta() && actual.puedeSalir()) {
            menu();
        }
    }

    /** Vuelve al menú sin consultar a la pantalla (ya confirmó la salida o no tiene nada que perder). */
    public void menu() {
        if (Sesion.abierta()) {
            mostrar(new PntMenuPrincipal(this, Sesion.rol()));
        }
    }

    public void irAInicioSesion(Rol rol) {
        mostrar(new PntIniciarSesion(this, rol));
    }

    public void irAlAccesoDelSistema() {
        mostrar(new PntAccesoSistema(this));
    }

    /** Cerrar la ventana con la sesión abierta equivale a «Cerrar sesión»; sin sesión, a «Salir». */
    private void cerrarVentana() {
        if (Sesion.abierta()) {
            Sesion.solicitarCierre();
        } else {
            System.exit(0);
        }
    }
}
