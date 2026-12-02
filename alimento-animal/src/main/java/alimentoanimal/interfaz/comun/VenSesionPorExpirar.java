package alimentoanimal.interfaz.comun;

import alimentoanimal.app.Sesion;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * VEN-32-01 / VEN-33-01 — Sesión por expirar. Muestra MSG-32-07/33-07 con una cuenta regresiva
 * que se actualiza cada segundo. «Continuar sesión» reinicia el contador; «Cerrar sesión» abre VEN-32-03/33-03.
 */
public class VenSesionPorExpirar extends JDialog {

    private final String cus;
    private final long vence;
    private final JLabel texto = new JLabel();
    private final Timer cuenta;

    public VenSesionPorExpirar(JFrame dueño, String cus, long venceEnMs) {
        super(dueño, Mensajes.ventana("VEN-" + cus + "-01"), true);
        this.cus = cus;
        this.vence = venceEnMs;
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);

        JButton continuar = new JButton("Continuar sesión");
        continuar.setName("2");
        continuar.addActionListener(e -> {
            Sesion.continuar();
            cerrar();
        });
        JButton cerrarSesion = new JButton("Cerrar sesión");
        cerrarSesion.setName("3");
        cerrarSesion.addActionListener(e -> {
            cerrar();
            Sesion.solicitarCierre();
        });
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                Sesion.continuar();
                cerrar();
            }
        });

        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBorder(BorderFactory.createEmptyBorder(16, 18, 12, 18));
        panel.add(texto, BorderLayout.CENTER);
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        botones.add(continuar);
        botones.add(cerrarSesion);
        panel.add(botones, BorderLayout.SOUTH);
        setContentPane(panel);
        getRootPane().setDefaultButton(continuar);

        actualizar();
        cuenta = new Timer(1000, e -> actualizar());
        cuenta.start();
        pack();
        setLocationRelativeTo(dueño);
    }

    private void actualizar() {
        long restante = Math.max(0, (vence - System.currentTimeMillis() + 999) / 1000);
        String mmss = String.format("%02d:%02d", restante / 60, restante % 60);
        texto.setText(Dialogos.html(Mensajes.texto("MSG-" + cus + "-07", "mm:ss", mmss)));
    }

    private void cerrar() {
        cuenta.stop();
        dispose();
    }

    @Override
    public void dispose() {
        cuenta.stop();
        super.dispose();
    }
}
