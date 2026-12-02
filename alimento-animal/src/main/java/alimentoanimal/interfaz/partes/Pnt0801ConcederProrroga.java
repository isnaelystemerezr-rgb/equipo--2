package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlConcederProrroga;
import alimentoanimal.control.CtrlControlarObjeciones.Apertura;
import alimentoanimal.control.CtrlControlarObjeciones.Cambio;
import alimentoanimal.control.Errores;
import alimentoanimal.entidad.ParteObjetado;
import alimentoanimal.interfaz.comun.AreaTexto;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridLayout;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.time.LocalDateTime;

/**
 * PNT-08-01 Conceder prórroga (CUS-08). La objeción queda reservada para el usuario mientras la pantalla
 * está abierta; al salir por cualquier camino la reserva se libera ({@link #alCerrar()}).
 */
class Pnt0801ConcederProrroga extends Pantalla {

    /** Pasos 1 a 6. */
    static void abrir(VentanaPrincipal ventana, Pnt0601ObjecionesVencidas lista, ParteObjetado elegido) {
        if (!CtrlConcederProrroga.tienePermiso("Conceder prórroga")) {                       // CA-08
            Dialogos.aceptar(ventana, "VEN-08-08", "MSG-08-09");
            ventana.menu();
            return;
        }
        CtrlConcederProrroga ctrl = new CtrlConcederProrroga();
        Apertura a = lista.conReintento("VEN-08-06", "MSG-08-07", () -> ctrl.abrir(elegido));
        if (a == null) {
            return;
        }
        if (a.cambio() != null) {                                                             // pasos 3-4, CA-03/04
            if (avisarCambio(lista, a.cambio())) lista.recargar();
            return;
        }
        ventana.mostrar(new Pnt0801ConcederProrroga(ventana, ctrl, a, lista));
    }

    /** VEN-08-03 si ya tiene prórroga o VEN-08-04 si cambió de estado; true si hay que recargar la lista. */
    private static boolean avisarCambio(Component padre, Cambio c) {
        String numero = c.parte().parte().numero();
        if (CtrlConcederProrroga.PRORROGA_PREVIA.equals(c.estado())) {
            Dialogos.aceptar(padre, "VEN-08-03", "MSG-08-06", "número", numero);
            return false;
        }
        Dialogos.aceptar(padre, "VEN-08-04", "MSG-08-03", "número", numero, "estado", c.estado());
        return true;
    }

    private final CtrlConcederProrroga ctrl;
    private final Apertura apertura;
    private final ParteObjetado parte;
    private final Pnt0601ObjecionesVencidas lista;
    private final Formulario form = new Formulario();
    private final CampoTexto horas = CampoTexto.numero(2, false);
    private final JTextField nuevaFecha = new JTextField(16);
    private final AreaTexto observacion = new AreaTexto("Motivo de la prórroga", 4, 500);
    private final JButton otorgar = boton("1.05", "Otorgar", true);

    private Pnt0801ConcederProrroga(VentanaPrincipal ventana, CtrlConcederProrroga ctrl, Apertura apertura,
                                    Pnt0601ObjecionesVencidas lista) {
        super(ventana);
        this.ctrl = ctrl;
        this.apertura = apertura;
        this.parte = apertura.partes().get(0);
        this.lista = lista;

        JPanel datos = new JPanel(new GridLayout(2, 3, 10, 2));
        for (String t : new String[] {"N.º de parte", "Entidad", "Fecha límite actual"}) {
            datos.add(new JLabel(t));
        }
        for (String v : new String[] {parte.parte().numero(), parte.parte().codigoEntidad() + " – " + parte.parte().entidad(),
                Formato.fechaHora(parte.objecion().fechaLimite())}) {
            JTextField f = new JTextField(v, 12);
            f.setEditable(false);
            f.setCaretPosition(0);
            datos.add(f);
        }
        form.agregar("1.01", "Parte", datos);
        horas.setText(String.valueOf(CtrlConcederProrroga.HORAS_INICIALES));
        horas.setColumns(4);
        horas.setHorizontalAlignment(JTextField.LEFT);
        horas.addFocusListener(new FocusAdapter() {                                          // paso 8
            @Override
            public void focusLost(FocusEvent e) {
                calcular();
            }
        });
        horas.getDocument().addDocumentListener(alEscribir("1.02"));
        form.agregar("1.02", "Horas de prórroga (1 a " + ctrl.maxHoras() + ")", horas);
        nuevaFecha.setEditable(false);
        form.agregar("1.03", "Nueva fecha límite", nuevaFecha);
        observacion.getDocument().addDocumentListener(alEscribir("1.04"));                    // paso 10: no valida aún
        form.agregar("1.04", "Observación (20 a 500 caracteres)", observacion, observacion.conContador());
        calcular();

        otorgar.addActionListener(e -> otorgar());
        JButton cancelar = boton("1.06", "Cancelar", false);
        cancelar.addActionListener(e -> {                                                     // pasos 29-31
            if (puedeSalir()) volverALista(false);
        });
        add(arriba(form), BorderLayout.CENTER);
        add(botonera(otorgar, cancelar), BorderLayout.SOUTH);
    }

    private DocumentListener alEscribir(String id) {
        return new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { form.limpiar(id); }
            public void removeUpdate(DocumentEvent e) { form.limpiar(id); }
            public void changedUpdate(DocumentEvent e) { form.limpiar(id); }
        };
    }

    /** VR-02: 1.03 = ahora + horas; vacío si las horas no son válidas. Devuelve la fecha calculada o null. */
    private LocalDateTime calcular() {
        Integer h = ctrl.horas(horas.getText());
        LocalDateTime f = h == null ? null : CtrlConcederProrroga.nuevaFechaLimite(LocalDateTime.now(), h);
        nuevaFecha.setText(f == null ? "" : Formato.fechaHora(f));
        return f;
    }

    /** Pasos 11 a 28. */
    private void otorgar() {
        calcular();                                                                           // por si no se salió de 1.02
        Errores e = ctrl.validar(horas.getText(), observacion.getText());
        form.mostrar(e);                                                                      // pasos 12-14, estado 2
        if (e.hay()) {
            return;
        }
        int h = ctrl.horas(horas.getText());
        LocalDateTime f = calcular();                                                         // paso 15: recalcula VR-02
        if (Dialogos.ven(this, "VEN-08-01", "MSG-08-04", new String[] {"Sí, otorgar", "No"},
                "h", h, "número", parte.parte().numero(), "dd/mm/aaaa hh:mm", Formato.fechaHora(f)) != 0) {
            return;                                                                           // pasos 16-17
        }
        String obs = observacion.getText();
        CtrlConcederProrroga.Otorgada o = conReintento("VEN-08-06", "MSG-08-07", () -> ctrl.otorgar(parte, h, obs));
        if (o == null) {
            return;                                                                           // CA-06: conserva lo escrito
        }
        if (o.cambio() != null) {                                                             // paso 19
            avisarCambio(this, o.cambio());
            volverALista(true);
            return;
        }
        alCerrar();                                                                           // paso 22: libera la reserva
        Dialogos.aceptar(this, "VEN-08-02", "MSG-08-05", "número", parte.parte().numero(),
                "dd/mm/aaaa hh:mm", Formato.fechaHora(o.fechaLimite()));
        volverALista(true);                                                                   // pasos 27-28
    }

    private void volverALista(boolean recargar) {
        alCerrar();
        if (recargar) lista.recargar();
        ventana.mostrar(lista);
    }

    /** Pasos 30-31 (CA-05). */
    @Override
    public boolean puedeSalir() {
        boolean sinCambios = Formato.texto(observacion.getText()).isEmpty()
                && horas.getText().equals(String.valueOf(CtrlConcederProrroga.HORAS_INICIALES));
        return sinCambios || Dialogos.ven(this, "VEN-08-05", "MSG-08-10", new String[] {"Salir", "Seguir editando"}) == 0;
    }

    @Override
    public Pantalla llamador() {
        return lista;
    }

    @Override
    public void alCerrar() {
        apertura.reserva().close();
    }

    @Override
    public String cus() {
        return "08";
    }

    @Override
    public String titulo() {
        return "Conceder prórroga — " + parte.parte().numero();
    }

    @Override
    public JButton botonPorDefecto() {
        return otorgar;
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-08-07", "MSG-08-08", "Ir a inicio de sesión"};
    }
}
