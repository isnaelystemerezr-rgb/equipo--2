package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlProgramarInspeccion;
import alimentoanimal.control.Errores;
import alimentoanimal.entidad.OrdenInspeccion;
import alimentoanimal.interfaz.comun.AreaTexto;
import alimentoanimal.interfaz.comun.Archivos;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.JButton;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.time.LocalDate;

/** PNT-09-03 Reprogramar inspección (CUS-09, pasos 50 a 55). */
class Pnt0903ReprogramarInspeccion extends Pantalla {

    private final CtrlProgramarInspeccion ctrl;
    private final OrdenInspeccion orden;
    private final Pnt0902InspeccionesProgramadas lista;
    private final Formulario form = new Formulario();
    private final CampoTexto nueva = new CampoTexto("dd/mm/aaaa", 10);
    private final AreaTexto motivo = new AreaTexto(null, 3, 300);
    private final JButton confirmar = boton("8.04", "Confirmar", true);

    Pnt0903ReprogramarInspeccion(VentanaPrincipal ventana, CtrlProgramarInspeccion ctrl, OrdenInspeccion orden,
                                 Pnt0902InspeccionesProgramadas lista) {
        super(ventana);
        this.ctrl = ctrl;
        this.orden = orden;
        this.lista = lista;
        JTextField anterior = new JTextField(Formato.fecha(orden.fechaProgramada()), 10);
        anterior.setEditable(false);
        form.agregar("8.01", "Fecha anterior", anterior);
        nueva.setColumns(10);
        nueva.getDocument().addDocumentListener(limpiar("8.02"));
        form.agregar("8.02", "Nueva fecha", nueva);
        motivo.getDocument().addDocumentListener(limpiar("8.03"));
        form.agregar("8.03", "Motivo del cambio (20 a 300 caracteres)", motivo, motivo.conContador());
        confirmar.addActionListener(e -> confirmar());
        JButton cancelar = boton("8.05", "Cancelar", false);
        cancelar.addActionListener(e -> {
            if (puedeSalir()) ventana.mostrar(lista);
        });
        add(arriba(form), BorderLayout.CENTER);
        add(botonera(confirmar, cancelar), BorderLayout.SOUTH);
    }

    private DocumentListener limpiar(String id) {
        return new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { form.limpiar(id); }
            public void removeUpdate(DocumentEvent e) { form.limpiar(id); }
            public void changedUpdate(DocumentEvent e) { form.limpiar(id); }
        };
    }

    /** Pasos 51 a 55. */
    private void confirmar() {
        Errores e = CtrlProgramarInspeccion.validarReprogramacion(orden.fechaProgramada(), nueva.getText(), motivo.getText(),
                LocalDate.now(), ctrl.diasMax());
        form.mostrar(e);                                                                      // CA-11, estado 2
        if (e.hay()) {
            return;
        }
        LocalDate f = Formato.fecha(nueva.getText());
        Boolean noHabil = conReintento("VEN-09-09", "MSG-09-21", () -> ctrl.diaNoHabil(f));
        if (noHabil == null) {
            return;
        }
        if (noHabil && Dialogos.ven(this, "VEN-09-03", "MSG-09-05", new String[] {"Programar igual", "Cambiar fecha"},
                "fecha", Formato.fecha(f)) != 0) {                                            // paso 53
            nueva.requestFocusInWindow();
            return;
        }
        CtrlProgramarInspeccion.Reprogramada r = conReintento("VEN-09-09", "MSG-09-21",
                () -> ctrl.reprogramar(orden, f, motivo.getText()));
        if (r == null) {
            return;
        }
        if (r.estadoActual() != null) {
            Dialogos.aceptar(this, "VEN-10-06", "MSG-10-22", "orden", orden.numero(), "estado", r.estadoActual());
        } else {
            if (Dialogos.ven(this, "VEN-09-06", "MSG-09-18", new String[] {"Descargar orden", "Aceptar"}, "fecha",
                    Formato.fecha(r.fecha()), "número de orden", r.numero(), "orden anterior", r.anterior()) == 0) {
                Archivos.guardar(this, r.archivo(), r.pdf());
            }
        }
        lista.recargar();
        ventana.mostrar(lista);
    }

    @Override
    public boolean puedeSalir() {
        boolean vacio = Formato.texto(nueva.getText()).isEmpty() && Formato.texto(motivo.getText()).isEmpty();
        return vacio || Dialogos.ven(this, "VEN-09-04", "MSG-09-13", new String[] {"Salir", "Seguir editando"}) == 0;
    }

    @Override
    public Pantalla llamador() {
        return lista;
    }

    @Override
    public String cus() {
        return "09";
    }

    @Override
    public String titulo() {
        return "Reprogramar inspección — " + orden.numero();
    }

    @Override
    public JButton botonPorDefecto() {
        return confirmar;
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-09-08", "MSG-09-22", "Ir a inicio de sesión"};
    }
}
