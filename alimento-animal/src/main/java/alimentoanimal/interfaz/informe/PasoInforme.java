package alimentoanimal.interfaz.informe;

import alimentoanimal.app.Sesion;
import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlElaborarInforme;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.JLabel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;
import java.awt.BorderLayout;
import java.time.LocalDateTime;

/** Lo común de los pasos PNT-14-02 a PNT-14-06 del asistente de CUS-14: el borrador y «salir sin guardar». */
abstract class PasoInforme extends Pantalla {

    protected final CtrlElaborarInforme ctrl;
    protected final CtrlElaborarInforme.Borrador b;

    PasoInforme(VentanaPrincipal ventana, CtrlElaborarInforme ctrl, CtrlElaborarInforme.Borrador b) {
        super(ventana);
        setLayout(new BorderLayout(0, 8));
        this.ctrl = ctrl;
        this.b = b;
    }

    @Override
    public String cus() {
        return "14";
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-14-08", "MSG-14-24", "Ir a inicio de sesión"};
    }

    /** Copia lo escrito en la pantalla al borrador (antes de guardar o de cambiar de paso). */
    protected void tomarDatos() {}

    /** VEN-14-04 si hay cambios sin guardar: «Guardar y salir» o «Salir sin guardar». */
    @Override
    public boolean puedeSalir() {
        tomarDatos();
        if (!b.cambios) return true;
        int r = Dialogos.ven(this, "VEN-14-04", "MSG-14-20", new String[] {"Guardar y salir", "Salir sin guardar", "Cancelar"});
        if (r == 2) return false;
        return r == 1 || guardar(false);
    }

    /** Pasos 30, 55 y 69: guarda el borrador; con {@code avisar}, VEN-14-05 con la fecha y la hora. */
    protected boolean guardar(boolean avisar) {
        tomarDatos();
        Boolean hecho = conReintento("VEN-14-09", "MSG-14-23", () -> {
            ctrl.guardar(b, Sesion.usuario());
            return true;
        });
        if (hecho == null) return false;
        if (avisar) {
            LocalDateTime t = LocalDateTime.now();
            Dialogos.aceptar(this, "VEN-14-05", "MSG-14-22", "fecha", Formato.fecha(t.toLocalDate()),
                    "hora", String.format("%02d:%02d", t.getHour(), t.getMinute()));
        }
        return true;
    }

    /** «Salir» del asistente: VEN-14-04 si hace falta y vuelve a PNT-14-01. */
    protected void salir() {
        if (puedeSalir()) Pnt1401Informes.abrir(ventana, null);
    }

    /** Contador de palabras «n palabras (mín–máx)» bajo una sección. */
    static JLabel contadorPalabras(JTextComponent campo, int[] rango, Runnable alCambiar) {
        JLabel l = new JLabel();
        Runnable contar = () -> {
            l.setText(CtrlElaborarInforme.palabras(campo.getText()) + " palabras (" + rango[0] + "–" + rango[1] + ")");
            alCambiar.run();
        };
        campo.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { contar.run(); }
            public void removeUpdate(DocumentEvent e) { contar.run(); }
            public void changedUpdate(DocumentEvent e) { contar.run(); }
        });
        l.setText(CtrlElaborarInforme.palabras(campo.getText()) + " palabras (" + rango[0] + "–" + rango[1] + ")");
        return l;
    }

    static int palabrasDe(JTextComponent c) {
        return CtrlElaborarInforme.palabras(c.getText());
    }

    static DocumentListener alEscribir(Runnable r) {
        return new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { r.run(); }
            public void removeUpdate(DocumentEvent e) { r.run(); }
            public void changedUpdate(DocumentEvent e) { r.run(); }
        };
    }
}
