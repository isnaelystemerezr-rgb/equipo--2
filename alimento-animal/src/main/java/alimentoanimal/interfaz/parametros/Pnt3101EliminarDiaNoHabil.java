package alimentoanimal.interfaz.parametros;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlAdicionarDiaNoHabil;
import alimentoanimal.control.CtrlEliminarDiaNoHabil;
import alimentoanimal.control.CtrlGestionarParametros;
import alimentoanimal.control.Errores;
import alimentoanimal.entidad.DiaNoHabil;
import alimentoanimal.entidad.PlazoAfectado;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Pantalla;
import alimentoanimal.interfaz.comun.Tabla;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** PNT-31-01 Eliminar día no hábil (CUS-31). */
public class Pnt3101EliminarDiaNoHabil extends Pantalla {

    private static final String VEN_ERROR = "VEN-31-92";

    /** Pasos 1 a 6. */
    public static void abrir(VentanaPrincipal ventana) {
        if (!CtrlGestionarParametros.tienePermiso("Parámetros normativos > Eliminar día no hábil")) {
            Dialogos.aceptar(ventana, "VEN-31-91", "MSG-31-91");          // CA-09
            ventana.irAlMenu();
            return;
        }
        Pnt3101EliminarDiaNoHabil p = new Pnt3101EliminarDiaNoHabil(ventana);
        if (p.cargarAnio()) {
            ventana.mostrar(p);
        }
    }

    private final CtrlEliminarDiaNoHabil ctrl = new CtrlEliminarDiaNoHabil();
    private final Formulario form = new Formulario();
    private final JComboBox<Integer> anio = new JComboBox<>(CtrlAdicionarDiaNoHabil.anios().toArray(new Integer[0]));
    private final Tabla dias = new Tabla("Fecha", "Descripción");
    private final JLabel aviso = aviso("MSG-31-01");
    private final CampoTexto motivo = new CampoTexto(null, 200);
    private final JButton eliminar;
    private List<DiaNoHabil> lista = List.of();

    private Pnt3101EliminarDiaNoHabil(VentanaPrincipal ventana) {
        super(ventana);
        anio.setSelectedItem(LocalDate.now().getYear());
        anio.addActionListener(e -> cargarAnio());                        // paso 8: conserva 1.03
        form.agregar("1.01", "Año consultado", anio);
        dias.anchos(100, 360);
        JScrollPane desplazable = new JScrollPane(dias);
        desplazable.setPreferredSize(new Dimension(460, 180));
        JPanel conAviso = new JPanel(new BorderLayout());
        conAviso.add(desplazable, BorderLayout.CENTER);
        conAviso.add(aviso, BorderLayout.SOUTH);
        form.agregar("1.02", "Lista de días no hábiles", dias, conAviso);
        form.agregar("1.03", "Motivo de la eliminación", motivo);
        eliminar = boton("1.04", "Eliminar", true);
        eliminar.addActionListener(e -> eliminar());
        JButton cancelar = boton("1.05", "Cancelar", false);
        cancelar.addActionListener(e -> {
            if (puedeSalir()) {
                Pnt2601ParametrosNormativos.volver(ventana);
            }
        });
        // Paso 10: «Eliminar» se habilita al marcar un día.
        dias.getSelectionModel().addListSelectionListener(e -> eliminar.setEnabled(dias.getSelectedRow() >= 0));
        add(form, BorderLayout.CENTER);
        add(botonera(eliminar, cancelar), BorderLayout.SOUTH);
    }

    private boolean cargarAnio() {
        Integer a = (Integer) anio.getSelectedItem();
        List<DiaNoHabil> leidos = conReintento(VEN_ERROR, () -> ctrl.dias(a));     // CA-10
        if (leidos == null) {
            return false;
        }
        lista = leidos;
        List<Object[]> filas = new ArrayList<>();
        lista.forEach(d -> filas.add(new Object[] {Formato.fecha(d.fecha()), d.descripcion()}));
        dias.filas(filas);                                                // quita la selección
        mostrarAviso(aviso, lista.isEmpty() ? Mensajes.texto("MSG-31-01", "año", a) : null, false);   // CA-01
        eliminar.setEnabled(false);
        return true;
    }

    private DiaNoHabil seleccionado() {
        int f = dias.getSelectedRow();
        return f < 0 ? null : lista.get(f);
    }

    @Override
    public String cus() {
        return "31";
    }

    @Override
    public String titulo() {
        return "Eliminar día no hábil";
    }

    @Override
    public JButton botonPorDefecto() {
        return eliminar;
    }

    /** Pasos 16 a 42. */
    private void eliminar() {
        DiaNoHabil d = seleccionado();
        String m = motivo.getText();
        Errores e = ctrl.validar(d, m);
        form.mostrar(e);                                                  // CA-02, CA-03
        if (e.hay()) {
            return;
        }
        String fechaTexto = Formato.fecha(d.fecha());
        if (!sigueRegistrado(d)) {
            return;
        }
        List<PlazoAfectado> plazos = conReintento(VEN_ERROR, () -> ctrl.plazosAfectados(d, m));
        if (plazos == null) {
            return;
        }
        if (!plazos.isEmpty() && !VenPlazosAfectados.mostrar(this, "31", "MSG-31-06", fechaTexto, plazos)) {
            return;                                                       // CA-04, paso 26
        }
        if (Dialogos.ven(this, "VEN-31-02", "MSG-31-07", new String[] {"Eliminar", "Volver"},
                "fecha", fechaTexto, "descripción", d.descripcion(), "motivo", Formato.texto(m)) != 0) {
            return;                                                       // paso 32
        }
        CtrlEliminarDiaNoHabil.Eliminado r = conReintento(VEN_ERROR, () -> ctrl.eliminar(d, m));
        if (r == null) {
            return;
        }
        if (r.yaEliminado()) {                                            // paso 34
            Dialogos.aceptar(this, "VEN-31-05", "MSG-31-05", "fecha", fechaTexto);
            cargarAnio();
            return;
        }
        Dialogos.aceptar(this, "VEN-31-03", "MSG-31-08", "fecha", fechaTexto, "n", r.recalculados());
        Pnt2601ParametrosNormativos.volver(ventana);                      // paso 42
    }

    /** VR-03 (CA-06): si otro usuario ya lo eliminó, avisa y recarga la lista. */
    private boolean sigueRegistrado(DiaNoHabil d) {
        Boolean sigue = conReintento(VEN_ERROR, () -> ctrl.sigueRegistrado(d));
        if (sigue != null && !sigue) {
            Dialogos.aceptar(this, "VEN-31-05", "MSG-31-05", "fecha", Formato.fecha(d.fecha()));
            cargarAnio();
        }
        return Boolean.TRUE.equals(sigue);
    }

    /** Pasos 13 a 15: VEN-31-04 si hay un día seleccionado o un motivo escrito. */
    @Override
    public boolean puedeSalir() {
        boolean escrito = seleccionado() != null || !motivo.getText().isBlank();
        return !escrito || Dialogos.ven(this, "VEN-31-04", "MSG-31-93",
                new String[] {"Salir", "Seguir editando"}) == 0;
    }
}
