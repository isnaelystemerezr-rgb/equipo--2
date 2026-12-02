package alimentoanimal.interfaz.parametros;

import alimentoanimal.entidad.PlazoAfectado;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Tabla;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

/**
 * VEN-30-01 / VEN-31-01 — Plazos en curso. Además del mensaje (MSG-30-07 / MSG-31-06), lista los partes
 * afectados: entidad, categoría, período, fecha límite actual y fecha límite nueva. «Continuar» / «Cancelar».
 */
public class VenPlazosAfectados extends JDialog {

    private boolean continuar;

    private VenPlazosAfectados(Window dueño, String cus, String msgId, String fecha, List<PlazoAfectado> plazos) {
        super(dueño, Mensajes.ventana("VEN-" + cus + "-01"), ModalityType.APPLICATION_MODAL);
        JLabel texto = new JLabel(Dialogos.html(Mensajes.texto(msgId, "fecha", fecha, "n", plazos.size())));
        Tabla tabla = new Tabla("Entidad", "Categoría", "Período", "Fecha límite actual", "Fecha límite nueva");
        List<Object[]> filas = new ArrayList<>();
        for (PlazoAfectado p : plazos) {
            filas.add(new Object[] {p.entidad(), p.categoria(),
                    String.format("%02d/%d", p.periodo().getMonthValue(), p.periodo().getYear()),
                    Formato.fecha(p.actual()), Formato.fecha(p.nuevo())});
        }
        tabla.filas(filas);
        JScrollPane desplazable = new JScrollPane(tabla);
        desplazable.setPreferredSize(new Dimension(640, 200));

        JButton seguir = new JButton("Continuar");
        seguir.addActionListener(e -> {
            continuar = true;
            dispose();
        });
        JButton cancelar = new JButton("Cancelar");
        cancelar.addActionListener(e -> dispose());
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        botones.add(seguir);
        botones.add(cancelar);

        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(14, 16, 10, 16));
        panel.add(texto, BorderLayout.NORTH);
        panel.add(desplazable, BorderLayout.CENTER);
        panel.add(botones, BorderLayout.SOUTH);
        setContentPane(panel);
        getRootPane().setDefaultButton(seguir);
        pack();
        setLocationRelativeTo(dueño);
    }

    /** Muestra la ventana y devuelve true si el usuario pulsa «Continuar». */
    public static boolean mostrar(Component padre, String cus, String msgId, String fecha, List<PlazoAfectado> plazos) {
        VenPlazosAfectados v = new VenPlazosAfectados(SwingUtilities.getWindowAncestor(padre), cus, msgId, fecha, plazos);
        v.setVisible(true);
        return v.continuar;
    }
}
