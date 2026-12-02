package alimentoanimal.interfaz.parametros;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlGestionarParametros;
import alimentoanimal.control.CtrlModificarParametro;
import alimentoanimal.control.Errores;
import alimentoanimal.control.ReglaParametro;
import alimentoanimal.entidad.ParametroNormativo;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.JButton;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.time.LocalDate;
import java.util.List;

/** PNT-28-02 Modificar valor de parámetro (CUS-28). */
public class Pnt2802ModificarValor extends Pantalla {

    private final CtrlModificarParametro ctrl;
    private final ParametroNormativo p;
    private final Formulario form = new Formulario();
    private final CampoTexto nuevo;
    private final CampoTexto vigencia = new CampoTexto("dd/mm/aaaa", 10);
    private final CampoTexto motivo = new CampoTexto(null, 250);
    private final String vigenciaInicial = Formato.fecha(LocalDate.now().plusDays(1));
    private final JButton guardar;

    Pnt2802ModificarValor(VentanaPrincipal ventana, CtrlModificarParametro ctrl, ParametroNormativo p) {
        super(ventana);
        this.ctrl = ctrl;
        this.p = p;
        nuevo = new CampoTexto(null, 20, ReglaParametro.de(p).decimales() > 0);
        form.agregar("2.01", "Parámetro", soloLectura(p.clave() + " — " + p.nombre()));
        form.agregar("2.02", "Valor actual", soloLectura(CtrlGestionarParametros.valor(p, p.valor()) + " " + p.unidad()));
        form.agregar("2.03", "Nuevo valor", nuevo);
        vigencia.setText(vigenciaInicial);                                // por defecto: mañana
        form.agregar("2.04", "Vigente desde", vigencia);
        form.agregar("2.05", "Motivo del cambio", motivo);
        guardar = boton("2.06", "Guardar", true);
        guardar.addActionListener(e -> guardar());
        JButton cancelar = boton("2.07", "Cancelar", false);
        cancelar.addActionListener(e -> {
            if (puedeSalir()) {
                Pnt2801SeleccionarParametro.abrir(ventana);
            }
        });
        add(form, BorderLayout.NORTH);
        add(botonera(guardar, cancelar), BorderLayout.SOUTH);
    }

    static JTextField soloLectura(String texto) {
        JTextField t = new JTextField(texto);
        t.setEditable(false);
        return t;
    }

    @Override
    public String cus() {
        return "28";
    }

    @Override
    public String titulo() {
        return "Modificar valor de parámetro";
    }

    @Override
    public JButton botonPorDefecto() {
        return guardar;
    }

    /** Pasos 15 a 21 y, sin errores, 32 a 51. */
    private void guardar() {
        Errores e = ctrl.validarValor(p, nuevo.getText(), vigencia.getText(), motivo.getText());
        form.mostrar(e);                                                  // CA-03, CA-04, CA-05
        if (e.hay()) {
            return;
        }
        int dec = ReglaParametro.de(p).decimales();
        Pnt2801SeleccionarParametro.confirmarYGuardar(this, ventana, ctrl, List.of(p), List.of(nuevo.getText()),
                vigencia.getText(), motivo.getText(), p.nombre(), CtrlGestionarParametros.valor(p, p.valor()),
                Formato.decimal(Formato.decimal(nuevo.getText(), dec), dec), p.unidad());
    }

    /** Pasos 52 a 54: VEN-28-04 si se escribió algo. */
    @Override
    public boolean puedeSalir() {
        boolean escrito = !nuevo.getText().isBlank() || !motivo.getText().isBlank()
                || !vigencia.getText().equals(vigenciaInicial);
        return !escrito || Dialogos.ven(this, "VEN-28-04", "MSG-28-93",
                new String[] {"Salir", "Seguir editando"}) == 0;
    }
}
