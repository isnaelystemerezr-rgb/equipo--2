package alimentoanimal.interfaz.parametros;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlGestionarParametros;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.GridBagLayout;
import java.awt.GridLayout;

/**
 * PNT-26-01 Parámetros normativos (CUS-26). Seis botones y ningún dato editable; no ofrece adicionar ni
 * eliminar parámetros (paso 8).
 */
public class Pnt2601ParametrosNormativos extends Pantalla {

    /** Pasos 1 a 7. */
    public static void abrir(VentanaPrincipal ventana, String opcion) {
        if (!CtrlGestionarParametros.tienePermiso(opcion)) {
            Dialogos.aceptar(ventana, "VEN-26-91", "MSG-26-91");          // CA-01
            ventana.irAlMenu();
            return;
        }
        volver(ventana);
    }

    static void volver(VentanaPrincipal ventana) {
        ventana.mostrar(new Pnt2601ParametrosNormativos(ventana));
    }

    private final JButton consultar;

    private Pnt2601ParametrosNormativos(VentanaPrincipal ventana) {
        super(ventana);
        consultar = boton("1.01", "Consultar parámetros", true);
        consultar.addActionListener(e -> Pnt2701ConsultarParametros.abrir(ventana));
        JButton modificar = boton("1.02", "Modificar parámetro", false);
        modificar.addActionListener(e -> Pnt2801SeleccionarParametro.abrir(ventana));
        JButton historial = boton("1.03", "Consultar historial de cambios", false);
        historial.addActionListener(e -> Pnt2901HistorialCambios.abrir(ventana));
        JButton adicionar = boton("1.04", "Adicionar día no hábil", false);
        adicionar.addActionListener(e -> Pnt3001AdicionarDiaNoHabil.abrir(ventana));
        JButton eliminar = boton("1.05", "Eliminar día no hábil", false);
        eliminar.addActionListener(e -> Pnt3101EliminarDiaNoHabil.abrir(ventana));
        JButton menu = boton("1.06", "Volver al menú principal", false);
        menu.addActionListener(e -> ventana.irAlMenu());

        JPanel columna = new JPanel(new GridLayout(0, 1, 0, 10));
        for (JButton b : new JButton[] {consultar, modificar, historial, adicionar, eliminar, menu}) {
            columna.add(b);
        }
        JPanel centro = new JPanel(new GridBagLayout());
        centro.add(columna);
        add(centro);
    }

    @Override
    public String cus() {
        return "26";
    }

    @Override
    public String titulo() {
        return "Parámetros normativos";
    }

    @Override
    public JButton botonPorDefecto() {
        return consultar;
    }
}
