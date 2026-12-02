package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlRegistrarParte;
import alimentoanimal.interfaz.comun.Archivos;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Font;

/**
 * PNT-01-07 Comprobante de registro (CUS-01, pasos 61 a 65). Estado 2 si el parte quedó fuera de plazo
 * (CA-14). El comprobante también queda guardado en la base (DOC-01-01).
 */
class Pnt0107Comprobante extends Pantalla {

    private final JButton cerrar = boton("7.06", "Cerrar", true);

    Pnt0107Comprobante(VentanaPrincipal ventana, CtrlRegistrarParte.Registrado r) {
        super(ventana);
        String indicador = r.fueraDePlazo() ? "FUERA DE PLAZO" : "En plazo";
        JLabel aviso = aviso("7.00");
        mostrarAviso(aviso, Mensajes.texto("MSG-01-29", "número", r.numero(), "En plazo │ FUERA DE PLAZO", indicador), false);

        Formulario form = new Formulario();
        JTextField numero = soloLectura(r.numero());
        numero.setFont(numero.getFont().deriveFont(Font.BOLD, 16f));
        form.agregar("7.01", "Número de registro", numero);
        form.agregar("7.02", "Estado del parte", soloLectura("Recibido"));
        JTextField plazo = soloLectura(indicador);
        plazo.setForeground(r.fueraDePlazo() ? Pnt0101DatosParte.AMBAR : Pnt0101DatosParte.VERDE);
        plazo.setFont(plazo.getFont().deriveFont(Font.BOLD));
        form.agregar("7.03", "Indicador de plazo", plazo);

        JButton descargar = boton("7.04", "Descargar comprobante", false);
        descargar.addActionListener(e -> Archivos.guardar(this, r.nombreComprobante(), r.comprobante()));   // paso 63
        JButton otro = boton("7.05", "Registrar otro parte", false);
        otro.addActionListener(e -> Pnt0101DatosParte.abrir(ventana, "Registrar parte primario"));
        cerrar.addActionListener(e -> ventana.menu());

        add(aviso, BorderLayout.NORTH);
        add(arriba(form), BorderLayout.CENTER);
        add(botonera(descargar, otro, cerrar), BorderLayout.SOUTH);
    }

    private static JTextField soloLectura(String texto) {
        JTextField f = new JTextField(texto, 20);
        f.setEditable(false);
        return f;
    }

    @Override
    public String cus() {
        return "01";
    }

    @Override
    public String titulo() {
        return "Registrar parte primario — Comprobante de registro";
    }

    @Override
    public JButton botonPorDefecto() {
        return cerrar;
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-01-12", "MSG-01-33", "Iniciar sesión"};
    }
}
