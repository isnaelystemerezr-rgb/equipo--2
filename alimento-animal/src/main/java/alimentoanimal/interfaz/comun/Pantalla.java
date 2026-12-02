package alimentoanimal.interfaz.comun;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.ErrorSistema;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;

/**
 * Base de las pantallas PNT-NN-nn. Cada pantalla sabe a qué caso de uso pertenece, para mostrar
 * sus propias ventanas (por ejemplo, VEN-NN-90 cuando la sesión expira estando en ella).
 */
public abstract class Pantalla extends JPanel {

    protected final VentanaPrincipal ventana;

    protected Pantalla(VentanaPrincipal ventana) {
        super(new BorderLayout(0, 12));
        this.ventana = ventana;
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
    }

    /** Número del caso de uso al que pertenece la pantalla, p. ej. «21». */
    public abstract String cus();

    /** Título que se muestra en la barra superior. */
    public abstract String titulo();

    /** Botón destacado: el que se activa con Intro. */
    public JButton botonPorDefecto() {
        return null;
    }

    /**
     * Se consulta antes de abandonar la pantalla por «Inicio». Las pantallas con datos sin guardar
     * muestran su propia ventana de «salir sin guardar» y devuelven la respuesta.
     */
    public boolean puedeSalir() {
        return true;
    }

    /**
     * Pantalla desde la que se abrió esta y a la que vuelve (p. ej. PNT-12-01 vuelve a PNT-02-02), o null.
     * Mientras se pasa de una a otra, la ventana no da por abandonada la llamadora.
     */
    public Pantalla llamador() {
        return null;
    }

    /**
     * Se llama al abandonar la pantalla (otra la reemplaza o la sesión termina) para liberar lo que
     * tenga reservado, como la reserva del parte en CUS-02.
     */
    public void alCerrar() {}

    /**
     * Ventana de sesión expirada propia del caso de uso: identificador, mensaje y texto del botón.
     * Por defecto VEN-NN-90 con MSG-NN-90; null si el CUS no tiene una (se usa VEN-32-02/33-02).
     */
    public String[] sesionExpirada() {
        String ven = "VEN-" + cus() + "-90";
        return Mensajes.existe(ven) ? new String[] {ven, "MSG-" + cus() + "-90", "Ir a inicio de sesión"} : null;
    }

    /** Operación de un control que puede fallar con un error del sistema. */
    @FunctionalInterface
    public interface Operacion<T> {
        T ejecutar() throws ErrorSistema;
    }

    /**
     * Ejecuta la operación; si falla muestra la ventana de error del sistema del CUS (MSG-NN-92) con
     * «Reintentar» y «Cancelar». Devuelve el resultado, o null si el usuario cancela.
     */
    public <T> T conReintento(String venId, Operacion<T> op) {
        return conReintento(venId, "MSG-" + cus() + "-92", op);
    }

    /** Igual, para los CUS cuyo mensaje de error del sistema no es el MSG-NN-92. */
    public <T> T conReintento(String venId, String msgId, Operacion<T> op) {
        while (true) {
            try {
                return op.ejecutar();
            } catch (ErrorSistema e) {
                if (!Dialogos.reintentar(this, venId, msgId, e.codigo())) {
                    return null;
                }
            }
        }
    }

    // --- utilidades comunes de las pantallas ---

    protected static JPanel botonera(JButton... botones) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        for (JButton b : botones) {
            p.add(b);
        }
        return p;
    }

    protected static JButton boton(String id, String texto, boolean destacado) {
        JButton b = new Boton(texto, destacado);
        b.setName(id);
        return b;
    }

    /** Pone el componente arriba del espacio disponible (los formularios no quedan centrados en vertical). */
    protected static JPanel arriba(JComponent c) {
        JPanel p = new JPanel(new BorderLayout());
        p.add(c, BorderLayout.NORTH);
        return p;
    }

    /** Texto de ayuda o aviso que se muestra en la propia pantalla (no en una ventana). */
    protected static JLabel aviso(String id) {
        JLabel l = new JLabel(" ");
        l.setName(id);
        return l;
    }

    protected static void mostrarAviso(JLabel aviso, String texto, boolean esError) {
        aviso.setText(texto == null || texto.isEmpty() ? " " : texto);
        aviso.setForeground(esError ? Formulario.ROJO : new Color(0x1F, 0x4E, 0x79));
    }
}
