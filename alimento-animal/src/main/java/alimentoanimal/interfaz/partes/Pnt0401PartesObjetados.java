package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlRegistrarRectificacion;
import alimentoanimal.entidad.ParteObjetado;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Pantalla;
import alimentoanimal.interfaz.comun.Tabla;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * PNT-04-01 Partes objetados (CUS-04, pasos 1 a 12). Por el cambio C11 también lista los partes con el
 * incumplimiento ya registrado, con el estado del plazo «VENCIDA · incumplimiento».
 */
public class Pnt0401PartesObjetados extends Pantalla {

    /** Pasos 1 a 5. */
    public static void abrir(VentanaPrincipal ventana, String opcion) {
        if (!CtrlRegistrarRectificacion.tienePermiso(opcion)) {
            Dialogos.aceptar(ventana, "VEN-04-09", "MSG-04-17");
            ventana.menu();
            return;
        }
        Pnt0401PartesObjetados p = new Pnt0401PartesObjetados(ventana, new CtrlRegistrarRectificacion());
        if (p.recargar()) {
            ventana.mostrar(p);
        } else {
            ventana.menu();
        }
    }

    private final CtrlRegistrarRectificacion ctrl;
    private final JComboBox<String> filtro = new JComboBox<>(new String[] {CtrlRegistrarRectificacion.TODOS,
            CtrlRegistrarRectificacion.EN_PLAZO, CtrlRegistrarRectificacion.VENCIDA});
    private final JLabel aviso = aviso("1.00");
    private final Tabla tabla = new Tabla("Entidad", "Parte", "Categoría", "Objetado el", "Fecha límite", "Estado del plazo");
    private final JButton registrar = boton("1.03", "Registrar rectificación", true);
    private List<ParteObjetado> mostrados = new ArrayList<>();

    private Pnt0401PartesObjetados(VentanaPrincipal ventana, CtrlRegistrarRectificacion ctrl) {
        super(ventana);
        this.ctrl = ctrl;
        filtro.setName("1.01");
        tabla.setName("1.02");
        tabla.anchos(230, 130, 190, 120, 120, 170);
        filtro.addActionListener(e -> recargar());
        registrar.addActionListener(e -> registrar());
        JButton volver = boton("1.04", "Volver", false);
        volver.addActionListener(e -> ventana.menu());
        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filtros.add(new JLabel("Estado del plazo"));
        filtros.add(filtro);
        JPanel arriba = new JPanel(new BorderLayout(0, 4));
        arriba.add(filtros, BorderLayout.NORTH);
        arriba.add(aviso, BorderLayout.SOUTH);
        add(arriba, BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(botonera(registrar, volver), BorderLayout.SOUTH);
    }

    /** Pasos 3, 5 y 7. */
    boolean recargar() {
        List<ParteObjetado> todos = conReintento("VEN-04-08", "MSG-04-15", ctrl::pendientes);
        if (todos == null) {
            return false;
        }
        mostrados = CtrlRegistrarRectificacion.filtrar(todos, (String) filtro.getSelectedItem());
        List<Object[]> filas = new ArrayList<>();
        for (ParteObjetado x : mostrados) {
            filas.add(new Object[] {x.parte().entidad(), x.parte().numero(), x.parte().categoria().nombre,
                    Formato.fechaHora(x.objecion().emitida()), Formato.fechaHora(x.objecion().fechaLimite()), x.estadoPlazo()});
        }
        tabla.filas(filas);
        registrar.setEnabled(!mostrados.isEmpty());                                           // CA-01
        mostrarAviso(aviso, mostrados.isEmpty() ? Mensajes.texto("MSG-04-01") : null, false);
        return true;
    }

    /** Pasos 8 a 12. */
    private void registrar() {
        int f = tabla.getSelectedRow();
        if (f < 0) {
            mostrarAviso(aviso, Mensajes.texto("MSG-04-02"), true);                          // CA-02
            return;
        }
        CtrlRegistrarRectificacion.Apertura a = conReintento("VEN-04-08", "MSG-04-15", () -> ctrl.abrir(mostrados.get(f)));
        if (a == null) {
            return;
        }
        if (a.estadoActual() != null) {                                                       // CA-07
            Dialogos.aceptar(this, "VEN-04-05", "MSG-04-14", "número", a.parte().parte().numero(), "estado", a.estadoActual());
            recargar();
            return;
        }
        ventana.mostrar(new Pnt0402RegistrarRectificacion(ventana, ctrl, a, this));
    }

    @Override
    public String cus() {
        return "04";
    }

    @Override
    public String titulo() {
        return "Registrar rectificación recibida — Partes objetados";
    }

    @Override
    public JButton botonPorDefecto() {
        return registrar;
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-04-07", "MSG-04-16", "Ir a inicio de sesión"};
    }
}
