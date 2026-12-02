package alimentoanimal.interfaz.parametros;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlConsultarHistorial;
import alimentoanimal.control.CtrlConsultarHistorial.Opcion;
import alimentoanimal.control.CtrlConsultarHistorial.Periodo;
import alimentoanimal.control.CtrlGestionarParametros;
import alimentoanimal.control.Errores;
import alimentoanimal.entidad.CambioHistorial;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.JButton;
import javax.swing.JComboBox;
import java.awt.BorderLayout;
import java.time.LocalDate;
import java.util.List;

/** PNT-29-01 Historial de cambios (CUS-29): filtros de la consulta. */
public class Pnt2901HistorialCambios extends Pantalla {

    static final String VEN_ERROR = "VEN-29-92";

    /** Pasos 1 a 6. */
    public static void abrir(VentanaPrincipal ventana) {
        if (!CtrlGestionarParametros.tienePermiso("Parámetros normativos > Consultar historial de cambios")) {
            Dialogos.aceptar(ventana, "VEN-29-91", "MSG-29-91");          // CA-06
            ventana.irAlMenu();
            return;
        }
        Pnt2901HistorialCambios p = new Pnt2901HistorialCambios(ventana);
        List<Opcion> opciones = p.conReintento(VEN_ERROR, p.ctrl::opciones);         // CA-07
        if (opciones != null) {
            opciones.forEach(p.parametro::addItem);
            p.parametro.setSelectedIndex(-1);
            ventana.mostrar(p);
        }
    }

    private final CtrlConsultarHistorial ctrl = new CtrlConsultarHistorial();
    private final Formulario form = new Formulario();
    private final JComboBox<Opcion> parametro = new JComboBox<>();
    private final CampoTexto desde = new CampoTexto("dd/mm/aaaa", 10);
    private final CampoTexto hasta = new CampoTexto("dd/mm/aaaa", 10);
    private final JButton consultar;

    private Pnt2901HistorialCambios(VentanaPrincipal ventana) {
        super(ventana);
        form.agregar("1.01", "Parámetro", parametro);
        desde.setText(Formato.fecha(LocalDate.of(LocalDate.now().getYear(), 1, 1)));
        hasta.setText(Formato.fecha(LocalDate.now()));
        form.agregar("1.02", "Desde", desde);
        form.agregar("1.03", "Hasta", hasta);
        consultar = boton("1.04", "Consultar", true);
        consultar.addActionListener(e -> consultar());
        JButton volver = boton("1.05", "Volver", false);
        volver.addActionListener(e -> Pnt2601ParametrosNormativos.volver(ventana));   // paso 23
        add(form, BorderLayout.NORTH);
        add(botonera(consultar, volver), BorderLayout.SOUTH);
    }

    @Override
    public String cus() {
        return "29";
    }

    @Override
    public String titulo() {
        return "Historial de cambios";
    }

    @Override
    public JButton botonPorDefecto() {
        return consultar;
    }

    /** Pasos 8 a 16. */
    private void consultar() {
        Opcion o = (Opcion) parametro.getSelectedItem();
        Errores e = ctrl.validar(o, desde.getText(), hasta.getText());
        form.mostrar(e);                                                  // CA-02, CA-03, CA-04
        if (e.hay()) {
            return;
        }
        Periodo p = ctrl.periodo(desde.getText(), hasta.getText());
        List<CambioHistorial> cambios = conReintento(VEN_ERROR, () -> ctrl.consultar(o, p));
        if (cambios != null) {
            ventana.mostrar(new Pnt2902ResultadoHistorial(ventana, this, o, p, cambios));
        }
    }
}
