package alimentoanimal.interfaz.entidades;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlGestionarEntidades;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.GridBagLayout;
import java.awt.GridLayout;

/**
 * PNT-20-01 Entidades productivas — operaciones (CUS-20). Solo enruta: no lee ni guarda datos
 * y no ofrece eliminar (VR-06).
 */
public class Pnt2001EntidadesOperaciones extends Pantalla {

    /** Pasos 1 a 5: comprueba el grupo (VR-01) y despliega la pantalla. */
    public static void abrir(VentanaPrincipal ventana, String opcion) {
        if (!CtrlGestionarEntidades.tienePermiso(opcion)) {
            Dialogos.aceptar(ventana, "VEN-20-91", "MSG-20-91");          // CA-01
            ventana.irAlMenu();
            return;
        }
        ventana.mostrar(new Pnt2001EntidadesOperaciones(ventana));
    }

    private final JButton adicionar;

    public Pnt2001EntidadesOperaciones(VentanaPrincipal ventana) {
        super(ventana);
        JLabel ayuda = aviso("1.01");
        ayuda.setText("Elija la operación que desea realizar sobre las entidades productivas.");
        adicionar = boton("1.02", "Adicionar entidad", true);
        adicionar.addActionListener(e -> Pnt2101AdicionarEntidad.abrir(ventana));
        JButton consultar = boton("1.03", "Consultar entidad", false);
        consultar.addActionListener(e -> Pnt2201ConsultarEntidades.abrir(ventana));
        JButton modificar = boton("1.04", "Modificar entidad", false);
        modificar.addActionListener(e -> Pnt2301SeleccionarEntidad.abrir(ventana, 0));
        JButton desactivar = boton("1.05", "Desactivar entidad", false);
        desactivar.addActionListener(e -> Pnt2401DesactivarEntidad.abrir(ventana));
        JButton reactivar = boton("1.06", "Reactivar entidad", false);
        reactivar.addActionListener(e -> Pnt2501ReactivarEntidad.abrir(ventana));
        JButton volver = boton("1.07", "Volver", false);
        volver.addActionListener(e -> ventana.irAlMenu());

        JPanel columna = new JPanel(new GridLayout(0, 1, 0, 10));
        for (JButton b : new JButton[] {adicionar, consultar, modificar, desactivar, reactivar, volver}) {
            columna.add(b);
        }
        JPanel centro = new JPanel(new GridBagLayout());
        centro.add(columna);
        add(ayuda, BorderLayout.NORTH);
        add(centro, BorderLayout.CENTER);
    }

    @Override
    public String cus() {
        return "20";
    }

    @Override
    public String titulo() {
        return "Entidades productivas — operaciones";
    }

    @Override
    public JButton botonPorDefecto() {
        return adicionar;
    }

    /** Vuelve a esta pantalla desde una especialización, sin datos arrastrados (paso 18). */
    static void volver(VentanaPrincipal ventana) {
        ventana.mostrar(new Pnt2001EntidadesOperaciones(ventana));
    }
}
