package alimentoanimal.interfaz.parametros;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlGestionarParametros;
import alimentoanimal.control.CtrlModificarParametro;
import alimentoanimal.control.Errores;
import alimentoanimal.entidad.ParametroNormativo;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.JButton;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * PNT-28-03 Modificar matriz de distribución (CUS-28): los cinco porcentajes en el orden 50-30-10-7-3
 * (3.01), la suma calculada al escribir (3.02), «Vigente desde» (3.03) y el motivo (3.04).
 */
public class Pnt2803ModificarMatriz extends Pantalla {

    private final CtrlModificarParametro ctrl;
    private final List<ParametroNormativo> matriz;
    private final Formulario form = new Formulario();
    private final List<CampoTexto> nuevos = new ArrayList<>();
    private final JTextField suma = new JTextField();
    private final CampoTexto vigencia = new CampoTexto("dd/mm/aaaa", 10);
    private final CampoTexto motivo = new CampoTexto(null, 250);
    private final String vigenciaInicial = Formato.fecha(LocalDate.now().plusDays(1));
    private final List<String> valoresIniciales = new ArrayList<>();
    private final JButton guardar;

    Pnt2803ModificarMatriz(VentanaPrincipal ventana, CtrlModificarParametro ctrl, List<ParametroNormativo> matriz) {
        super(ventana);
        this.ctrl = ctrl;
        this.matriz = matriz;
        DocumentListener recalcular = new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { actualizarSuma(); }
            public void removeUpdate(DocumentEvent e) { actualizarSuma(); }
            public void changedUpdate(DocumentEvent e) { actualizarSuma(); }
        };
        for (int i = 0; i < matriz.size(); i++) {
            ParametroNormativo p = matriz.get(i);
            CampoTexto c = new CampoTexto(null, 6, true);
            String actual = Formato.decimal(p.valor(), 2);
            c.setText(actual);                                            // precargado con el valor actual
            valoresIniciales.add(actual);
            c.getDocument().addDocumentListener(recalcular);
            nuevos.add(c);
            form.agregar("3.01." + (i + 1), p.nombre() + " (actual " + actual + " %)", c);
        }
        suma.setEditable(false);
        form.agregar("3.02", "Suma", suma);
        vigencia.setText(vigenciaInicial);
        form.agregar("3.03", "Vigente desde", vigencia);
        form.agregar("3.04", "Motivo del cambio", motivo);
        actualizarSuma();

        guardar = boton("3.05", "Guardar", true);
        guardar.addActionListener(e -> guardar());
        JButton cancelar = boton("3.06", "Cancelar", false);
        cancelar.addActionListener(e -> {
            if (puedeSalir()) {
                Pnt2801SeleccionarParametro.abrir(ventana);
            }
        });
        add(form, BorderLayout.NORTH);
        add(botonera(guardar, cancelar), BorderLayout.SOUTH);
    }

    private List<String> textos() {
        return nuevos.stream().map(CampoTexto::getText).toList();
    }

    /** Pasos 26-27: suma en centésimas; en rojo con MSG-28-09 si no es 100,00 (CA-06). */
    private void actualizarSuma() {
        BigDecimal s = CtrlModificarParametro.suma(textos());
        suma.setText(s == null ? "" : Formato.decimal(s, 2) + " %");
        if (s != null && s.compareTo(new BigDecimal("100.00")) != 0) {
            form.marcar("3.02", Mensajes.texto("MSG-28-09", "suma", Formato.decimal(s, 2)));
        } else {
            form.limpiar("3.02");
        }
    }

    @Override
    public String cus() {
        return "28";
    }

    @Override
    public String titulo() {
        return "Modificar matriz de distribución";
    }

    @Override
    public JButton botonPorDefecto() {
        return guardar;
    }

    /** Pasos 28 a 31 y, sin errores, 32 a 51. */
    private void guardar() {
        Errores e = ctrl.validarMatriz(matriz, textos(), vigencia.getText(), motivo.getText());
        form.mostrar(e);
        if (e.hay()) {
            return;
        }
        List<BigDecimal> despues = textos().stream().map(t -> Formato.decimal(t, 2)).toList();
        Pnt2801SeleccionarParametro.confirmarYGuardar(this, ventana, ctrl, matriz, textos(), vigencia.getText(),
                motivo.getText(), "Matriz de distribución",
                CtrlGestionarParametros.porcentajes(matriz.stream().map(ParametroNormativo::valor).toList()),
                CtrlGestionarParametros.porcentajes(despues), "%");
    }

    /** Pasos 52 a 54: VEN-28-04 si se cambió algo. */
    @Override
    public boolean puedeSalir() {
        boolean escrito = !textos().equals(valoresIniciales) || !motivo.getText().isBlank()
                || !vigencia.getText().equals(vigenciaInicial);
        return !escrito || Dialogos.ven(this, "VEN-28-04", "MSG-28-93",
                new String[] {"Salir", "Seguir editando"}) == 0;
    }
}
