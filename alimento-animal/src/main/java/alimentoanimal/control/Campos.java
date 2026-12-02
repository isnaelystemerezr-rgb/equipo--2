package alimentoanimal.control;

import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import java.math.BigDecimal;

/**
 * V-04 de CUS-01: convierte el texto de cada campo a su tipo y comprueba obligatoriedad, formato,
 * decimales y rango. Cada error queda en {@link Errores} con el identificador del campo, para
 * mostrarlos todos a la vez. Devuelve null si el campo está vacío o no es válido.
 */
final class Campos {

    private final Errores errores;

    Campos(Errores errores) {
        this.errores = errores;
    }

    Errores errores() {
        return errores;
    }

    static boolean vacio(String v) {
        return Formato.texto(v).isEmpty();
    }

    /** Campo obligatorio vacío: MSG-01-08. Devuelve true si estaba vacío. */
    boolean faltaObligatorio(String id, String v) {
        if (vacio(v)) {
            errores.agregar(id, Mensajes.texto("MSG-01-08"));
            return true;
        }
        return false;
    }

    /** Decimal con coma y hasta {@code decimales} decimales, entre {@code min} y {@code max} (MSG-01-10, 11). */
    BigDecimal decimal(String id, String v, int decimales, String min, String max, boolean obligatorio) {
        if (vacio(v)) {
            if (obligatorio) {
                errores.agregar(id, Mensajes.texto("MSG-01-08"));
            }
            return null;
        }
        BigDecimal d = Formato.decimal(v, decimales);
        if (d == null) {
            errores.agregar(id, Mensajes.texto("MSG-01-10", "n", decimales));
            return null;
        }
        return enRango(id, d, new BigDecimal(min), new BigDecimal(max), decimales) ? d : null;
    }

    /** Entero sin signo ni separadores, entre {@code min} y {@code max} (MSG-01-09, 11). */
    Integer entero(String id, String v, int min, int max, boolean obligatorio) {
        if (vacio(v)) {
            if (obligatorio) {
                errores.agregar(id, Mensajes.texto("MSG-01-08"));
            }
            return null;
        }
        String t = Formato.texto(v);
        if (!t.matches("\\d{1,9}")) {
            errores.agregar(id, Mensajes.texto("MSG-01-09"));
            return null;
        }
        BigDecimal d = new BigDecimal(t);
        return enRango(id, d, BigDecimal.valueOf(min), BigDecimal.valueOf(max), 0) ? d.intValue() : null;
    }

    boolean enRango(String id, BigDecimal d, BigDecimal min, BigDecimal max, int decimales) {
        if (d.compareTo(min) < 0 || d.compareTo(max) > 0) {
            errores.agregar(id, Mensajes.texto("MSG-01-11", "mín", Formato.decimal(min, decimales),
                    "máx", Formato.decimal(max, decimales)));
            return false;
        }
        return true;
    }

    /** Texto recortado y con espacios simples, de {@code min} a {@code max} caracteres (MSG-01-36). */
    String texto(String id, String v, int min, int max, boolean obligatorio) {
        String t = Formato.texto(v);
        if (t.isEmpty()) {
            if (obligatorio) {
                errores.agregar(id, Mensajes.texto("MSG-01-08"));
            }
            return null;
        }
        if (t.length() < min || t.length() > max) {
            errores.agregar(id, Mensajes.texto("MSG-01-36", "mín", min, "máx", max));
            return null;
        }
        return t;
    }

    /** Lista Sí · No: true, false o null si no se eligió. */
    static Boolean siNo(String v) {
        return "Sí".equals(v) ? Boolean.TRUE : "No".equals(v) ? Boolean.FALSE : null;
    }
}
