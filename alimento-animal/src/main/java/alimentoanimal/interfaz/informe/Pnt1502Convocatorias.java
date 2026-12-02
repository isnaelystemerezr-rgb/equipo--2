package alimentoanimal.interfaz.informe;

import alimentoanimal.app.Sesion;
import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlConvocarCta;
import alimentoanimal.entidad.Convocatoria;
import alimentoanimal.interfaz.comun.AreaTexto;
import alimentoanimal.interfaz.comun.Archivos;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Pantalla;
import alimentoanimal.interfaz.comun.Tabla;

import javax.swing.JButton;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;

/** PNT-15-02 Convocatorias registradas (CUS-15, pasos 33 a 40). */
public class Pnt1502Convocatorias extends Pantalla {

    /** Desde el menú (opción «Convocatorias») o tras VEN-15-02 con la nueva seleccionada. */
    public static void abrir(VentanaPrincipal ventana, String opcion, int seleccionada) {
        if (opcion != null && !CtrlConvocarCta.tienePermiso(opcion)) {
            Dialogos.aceptar(ventana, "VEN-15-06", "MSG-15-18");
            ventana.menu();
            return;
        }
        Pnt1502Convocatorias p = new Pnt1502Convocatorias(ventana, new CtrlConvocarCta());
        if (p.recargar(seleccionada)) ventana.mostrar(p);
    }

    private final CtrlConvocarCta ctrl;
    private final Formulario form = new Formulario();
    private final Tabla tabla = new Tabla("N.º", "Informe", "Fecha y hora", "Estado");
    private final AreaTexto motivo = new AreaTexto(null, 3, 300);
    private final JButton anular = boton("15.11", "Anular", false), descargar = boton("15.12", "Descargar citación", false);
    private List<Convocatoria> lista = new ArrayList<>();

    private Pnt1502Convocatorias(VentanaPrincipal ventana, CtrlConvocarCta ctrl) {
        super(ventana);
        setLayout(new BorderLayout(0, 8));
        this.ctrl = ctrl;
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.anchos(150, 300, 140, 110);
        tabla.textoVacio("No hay convocatorias registradas.");
        tabla.getSelectionModel().addListSelectionListener(e -> alElegir());
        JScrollPane s = new JScrollPane(tabla);
        s.setPreferredSize(new Dimension(720, 220));
        form.agregar("15.09", "Lista de convocatorias", tabla, s);
        motivo.getDocument().addDocumentListener(PasoInforme.alEscribir(() -> form.limpiar("15.10")));
        form.agregar("15.10", "Motivo de anulación", motivo, motivo.conContador());
        anular.addActionListener(e -> anular());
        descargar.addActionListener(e -> descargar());
        JButton volver = boton("15.13", "Volver", false);
        volver.addActionListener(e -> ventana.menu());
        add(arriba(form), BorderLayout.CENTER);
        add(botonera(anular, descargar, volver), BorderLayout.SOUTH);
        alElegir();
    }

    boolean recargar(int seleccionada) {
        List<Convocatoria> l = conReintento("VEN-15-05", "MSG-15-16", ctrl::convocatorias);
        if (l == null) return false;
        lista = l;
        List<Object[]> filas = new ArrayList<>();
        int sel = -1;
        for (int i = 0; i < l.size(); i++) {
            Convocatoria c = l.get(i);
            filas.add(new Object[] {c.numero(), c.informe(), Formato.fechaHora(c.fechaHora()), c.estado()});
            if (c.id() == seleccionada) sel = i;
        }
        tabla.filas(filas);
        if (sel >= 0) tabla.setRowSelectionInterval(sel, sel);
        return true;
    }

    private Convocatoria elegida() {
        int f = tabla.getSelectedRow();
        return f < 0 ? null : lista.get(f);
    }

    private void alElegir() {
        Convocatoria c = elegida();
        boolean vigente = c != null && c.estado().equals("Vigente");
        anular.setEnabled(vigente);
        descargar.setEnabled(c != null);
    }

    private void descargar() {
        Convocatoria c = elegida();
        Object[] doc = conReintento("VEN-15-05", "MSG-15-16", () -> ctrl.citacion(c.numero()));
        if (doc != null) Archivos.guardar(this, (String) doc[0], (byte[]) doc[1]);
    }

    /** Pasos 36 a 40. */
    private void anular() {
        Convocatoria c = elegida();
        if (!CtrlConvocarCta.longitud(motivo.getText(), 20, 300)) {                            // CA-07
            form.marcar("15.10", Mensajes.texto("MSG-15-20"));
            return;
        }
        // VEN-15-07 no tiene mensaje en el catálogo: su texto está en la tabla de la ventana (C15.5)
        if (Dialogos.texto(this, "VEN-15-07", "Confirmación", "¿Anular la convocatoria " + c.numero() + "? No se puede deshacer.",
                new String[] {"Anular", "Volver"}) != 0) {
            return;
        }
        Boolean hecho = conReintento("VEN-15-05", "MSG-15-16", () -> ctrl.anular(c.id(), motivo.getText(), Sesion.usuario()));
        if (hecho == null) return;
        motivo.setText("");
        recargar(c.id());
    }

    @Override
    public String cus() {
        return "15";
    }

    @Override
    public String titulo() {
        return "PNT-15-02 Convocatorias registradas";
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-15-06", "MSG-15-17", "Ir a inicio de sesión"};
    }
}
