package alimentoanimal.interfaz.comun;

import alimentoanimal.app.Sesion;

import javax.swing.JOptionPane;
import java.awt.Component;

/**
 * Ventanas emergentes VEN-NN-nn. Las que solo tienen texto y botones se muestran con JOptionPane;
 * el aspecto depende del tipo del mensaje (sección 2.2): error, advertencia, información o confirmación.
 */
public final class Dialogos {

    private Dialogos() {}

    /**
     * Muestra la ventana {@code venId} con el mensaje {@code msgId} y los botones indicados.
     * Devuelve el índice del botón pulsado. Cerrar con la X, o que la sesión termine mientras está
     * abierta, equivale al último botón (que en todas las ventanas es el de cancelar, volver o aceptar).
     */
    public static int ven(Component padre, String venId, String msgId, String[] botones, Object... datos) {
        int generacion = Sesion.generacion();
        int r = JOptionPane.showOptionDialog(padre, html(Mensajes.texto(msgId, datos)), Mensajes.ventana(venId),
                JOptionPane.DEFAULT_OPTION, tipo(msgId), null, botones, botones[0]);
        if (r < 0 || generacion != Sesion.generacion()) {
            return botones.length - 1;
        }
        return r;
    }

    /**
     * Ventana con un texto ya armado (p. ej. varias reglas incumplidas, una por línea) y el aspecto del
     * tipo indicado (Error, Advertencia, Información o Confirmación).
     */
    public static int texto(Component padre, String venId, String tipo, String texto, String[] botones) {
        int generacion = Sesion.generacion();
        int r = JOptionPane.showOptionDialog(padre, html(texto), Mensajes.ventana(venId), JOptionPane.DEFAULT_OPTION,
                tipoDe(tipo), null, botones, botones[0]);
        if (r < 0 || generacion != Sesion.generacion()) {
            return botones.length - 1;
        }
        return r;
    }

    /** Ventana con un solo botón «Aceptar». */
    public static void aceptar(Component padre, String venId, String msgId, Object... datos) {
        ven(padre, venId, msgId, new String[] {"Aceptar"}, datos);
    }

    /** Ventana de error del sistema (MSG-NN-92): true si el usuario pulsa «Reintentar». */
    public static boolean reintentar(Component padre, String venId, String msgId, String codigo) {
        return ven(padre, venId, msgId, new String[] {"Reintentar", "Cancelar"}, "id", codigo) == 0;
    }

    static int tipo(String msgId) {
        return tipoDe(Mensajes.tipo(msgId));
    }

    private static int tipoDe(String tipo) {
        switch (tipo) {
            case "Error": return JOptionPane.ERROR_MESSAGE;
            case "Advertencia": return JOptionPane.WARNING_MESSAGE;
            case "Confirmación": return JOptionPane.QUESTION_MESSAGE;
            default: return JOptionPane.INFORMATION_MESSAGE;
        }
    }

    /** Ajusta los textos largos a un ancho legible. */
    public static String html(String texto) {
        String t = texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
        return "<html><body style='width:360px'>" + t + "</body></html>";
    }
}
