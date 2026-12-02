package alimentoanimal.interfaz.parametros;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlAdicionarDiaNoHabil;
import alimentoanimal.control.CtrlGestionarParametros;
import alimentoanimal.control.Errores;
import alimentoanimal.entidad.DiaNoHabil;
import alimentoanimal.entidad.PlazoAfectado;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Pantalla;
import alimentoanimal.interfaz.comun.Tabla;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** PNT-30-01 Adicionar día no hábil (CUS-30). */
public class Pnt3001AdicionarDiaNoHabil extends Pantalla {

    private static final String VEN_ERROR = "VEN-30-92";

    /** Pasos 1 a 5. */
    public static void abrir(VentanaPrincipal ventana) {
        if (!CtrlGestionarParametros.tienePermiso("Parámetros normativos > Adicionar día no hábil")) {
            Dialogos.aceptar(ventana, "VEN-30-91", "MSG-30-91");          // CA-11
            ventana.irAlMenu();
            return;
        }
        Pnt3001AdicionarDiaNoHabil p = new Pnt3001AdicionarDiaNoHabil(ventana);
        String version = p.conReintento(VEN_ERROR, p.ctrl::version);     // CA-12
        if (version != null && p.cargarAnio()) {
            p.version = version;
            ventana.mostrar(p);
        }
    }

    private final CtrlAdicionarDiaNoHabil ctrl = new CtrlAdicionarDiaNoHabil();
    private final Formulario form = new Formulario();
    private final JComboBox<Integer> anio = new JComboBox<>(CtrlAdicionarDiaNoHabil.anios().toArray(new Integer[0]));
    private final Tabla dias = new Tabla("Fecha", "Descripción");
    private final CampoTexto fecha = new CampoTexto("dd/mm/aaaa", 10);
    private final CampoTexto descripcion = new CampoTexto("Ej.: Día del trabajador", 100);
    private final JButton agregar;
    private String version;

    private Pnt3001AdicionarDiaNoHabil(VentanaPrincipal ventana) {
        super(ventana);
        anio.setSelectedItem(LocalDate.now().getYear());
        anio.addActionListener(e -> cargarAnio());                        // paso 8: conserva 1.03 y 1.04
        form.agregar("1.01", "Año consultado", anio);
        JScrollPane desplazable = new JScrollPane(dias);
        desplazable.setPreferredSize(new Dimension(460, 180));
        dias.anchos(100, 360);
        form.agregar("1.02", "Días no hábiles registrados", dias, desplazable);
        form.agregar("1.03", "Fecha", fecha);
        form.agregar("1.04", "Descripción", descripcion);
        agregar = boton("1.05", "Agregar", true);
        agregar.addActionListener(e -> agregar());
        JButton cancelar = boton("1.06", "Cancelar", false);
        cancelar.addActionListener(e -> {
            if (puedeSalir()) {
                Pnt2601ParametrosNormativos.volver(ventana);
            }
        });
        add(form, BorderLayout.CENTER);
        add(botonera(agregar, cancelar), BorderLayout.SOUTH);
    }

    private boolean cargarAnio() {
        List<DiaNoHabil> lista = conReintento(VEN_ERROR, () -> ctrl.dias((Integer) anio.getSelectedItem()));
        if (lista == null) {
            return false;
        }
        List<Object[]> filas = new ArrayList<>();
        lista.forEach(d -> filas.add(new Object[] {Formato.fecha(d.fecha()), d.descripcion()}));
        dias.filas(filas);
        return true;
    }

    @Override
    public String cus() {
        return "30";
    }

    @Override
    public String titulo() {
        return "Adicionar día no hábil";
    }

    @Override
    public JButton botonPorDefecto() {
        return agregar;
    }

    /** Pasos 16 a 43. */
    private void agregar() {
        String f = fecha.getText();
        String d = descripcion.getText();
        Errores e = conReintento(VEN_ERROR, () -> ctrl.validar(f, d));
        if (e == null) {
            return;
        }
        form.mostrar(e);                                                  // CA-01 a CA-05
        if (e.hay()) {
            return;
        }
        String fechaTexto = Formato.fecha(Formato.fecha(f));
        List<PlazoAfectado> plazos = conReintento(VEN_ERROR, () -> ctrl.plazosAfectados(f, d));
        if (plazos == null) {
            return;
        }
        if (!plazos.isEmpty() && !VenPlazosAfectados.mostrar(this, "30", "MSG-30-07", fechaTexto, plazos)) {
            return;                                                       // CA-06, paso 28
        }
        if (Dialogos.ven(this, "VEN-30-02", "MSG-30-08", new String[] {"Confirmar", "Volver"},
                "fecha", fechaTexto, "descripción", Formato.texto(d)) != 0) {
            return;                                                       // paso 34
        }
        CtrlAdicionarDiaNoHabil.Guardado g = conReintento(VEN_ERROR, () -> ctrl.guardar(f, d, version));   // CA-12
        if (g == null) {
            return;
        }
        if (g.calendarioModificado()) {                                   // CA-08
            Dialogos.aceptar(this, "VEN-30-05", "MSG-30-10");
            abrir(ventana);
            return;
        }
        Dialogos.aceptar(this, "VEN-30-03", "MSG-30-09", "fecha", fechaTexto, "n", g.recalculados());
        Pnt2601ParametrosNormativos.volver(ventana);                      // paso 43
    }

    /** Pasos 13 a 15: VEN-30-04 si hay algo escrito. */
    @Override
    public boolean puedeSalir() {
        boolean escrito = !fecha.getText().isBlank() || !descripcion.getText().isBlank();
        return !escrito || Dialogos.ven(this, "VEN-30-04", "MSG-30-93",
                new String[] {"Salir", "Seguir editando"}) == 0;
    }
}
