package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlControlarObjeciones;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;

/**
 * PNT-05-01 Controlar objeciones vencidas (CUS-05, caso de uso general). No lee ni guarda datos: abre
 * CUS-06 y, con la selección hecha allí, CUS-07 o CUS-08.
 */
public class Pnt0501ObjecionesVencidas extends Pantalla {

    /** Pasos 1 a 5. */
    public static void abrir(VentanaPrincipal ventana, String opcion) {
        if (!CtrlControlarObjeciones.tienePermiso(opcion)) {                                 // CA-02
            Dialogos.aceptar(ventana, "VEN-05-02", "MSG-05-02");
            ventana.menu();
            return;
        }
        ventana.mostrar(new Pnt0501ObjecionesVencidas(ventana));
    }

    private final JButton consultar = boton("1.02", "Consultar objeciones vencidas", true);
    private final JButton incumplimiento = boton("1.03", "Registrar incumplimiento", false);
    private final JButton prorroga = boton("1.04", "Conceder prórroga", false);
    /** La consulta de CUS-06 de la que se volvió, con su selección (paso 8). */
    private Pnt0601ObjecionesVencidas consulta;

    private Pnt0501ObjecionesVencidas(VentanaPrincipal ventana) {
        super(ventana);
        JLabel texto = new JLabel("Elija la operación sobre las objeciones vencidas");
        texto.setName("1.01");
        consultar.addActionListener(e -> Pnt0601ObjecionesVencidas.abrir(ventana, this, consultar.getText()));
        incumplimiento.addActionListener(e -> {                                               // pasos 9-10
            ventana.mostrar(consulta);
            consulta.registrarIncumplimiento();
        });
        prorroga.addActionListener(e -> {                                                     // pasos 11-12
            ventana.mostrar(consulta);
            consulta.concederProrroga();
        });
        JButton volver = boton("1.05", "Volver", false);
        volver.addActionListener(e -> ventana.menu());                                        // pasos 13-14
        incumplimiento.setEnabled(false);                                                     // estado 2
        prorroga.setEnabled(false);

        JPanel opciones = new JPanel();
        opciones.setLayout(new BoxLayout(opciones, BoxLayout.Y_AXIS));
        opciones.setBorder(BorderFactory.createEmptyBorder(16, 24, 0, 0));
        opciones.add(texto);
        opciones.add(Box.createVerticalStrut(14));
        for (JButton b : new JButton[] {consultar, incumplimiento, prorroga}) {
            b.setAlignmentX(Component.LEFT_ALIGNMENT);
            b.setMaximumSize(new Dimension(300, 34));
            b.setPreferredSize(new Dimension(300, 34));
            opciones.add(b);
            opciones.add(Box.createVerticalStrut(8));
        }
        add(arriba(opciones), BorderLayout.CENTER);
        add(botonera(volver), BorderLayout.SOUTH);
    }

    /** Paso 8: al volver de CUS-06, habilita 1.03 y 1.04 si quedaron filas seleccionadas. */
    void volverDeConsulta(Pnt0601ObjecionesVencidas c) {
        consulta = c;
        boolean hay = !c.seleccion().isEmpty();
        incumplimiento.setEnabled(hay);
        prorroga.setEnabled(hay);
        ventana.mostrar(this);
    }

    @Override
    public String cus() {
        return "05";
    }

    @Override
    public String titulo() {
        return "Controlar objeciones vencidas";
    }

    @Override
    public JButton botonPorDefecto() {
        return consultar;
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-05-01", "MSG-05-01", "Ir a inicio de sesión"};
    }
}
