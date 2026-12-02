package alimentoanimal.interfaz.comun;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/** Formatos de datos de la sección 2.1 de la especificación. */
public final class Formato {

    private static final DateTimeFormatter FECHA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter FECHA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private Formato() {}

    /** Texto: recorta los extremos y reduce los espacios repetidos a uno. */
    public static String texto(String s) {
        return s == null ? "" : s.strip().replaceAll("\\s+", " ");
    }

    /** Para comparar y buscar sin distinguir mayúsculas ni tildes. */
    public static String clave(String s) {
        String sinTildes = Normalizer.normalize(texto(s), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase();
    }

    /** Fecha dd/mm/aaaa numérica y de calendario real; null si no cumple. */
    public static LocalDate fecha(String s) {
        String t = texto(s);
        if (!t.matches("\\d{2}/\\d{2}/\\d{4}")) {
            return null;
        }
        try {
            return LocalDate.parse(t, FECHA);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public static String fecha(LocalDate f) {
        return f == null ? "" : FECHA.format(f);
    }

    /** Fecha y hora dd/mm/aaaa hh:mm (24 h), numérica y real; null si no cumple. */
    public static LocalDateTime fechaHora(String s) {
        String t = texto(s);
        if (!t.matches("\\d{2}/\\d{2}/\\d{4} \\d{2}:\\d{2}")) {
            return null;
        }
        try {
            return LocalDateTime.parse(t, FECHA_HORA);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public static String fechaHora(LocalDateTime f) {
        return f == null ? "" : FECHA_HORA.format(f);
    }

    /**
     * Decimal con coma, sin signo ni separador de miles y hasta {@code decimales} decimales.
     * Acepta el punto (al pegar) como coma. Devuelve null si no cumple.
     */
    public static BigDecimal decimal(String s, int decimales) {
        String t = texto(s).replace('.', ',');
        String patron = decimales == 0 ? "\\d+" : "\\d+(,\\d{1," + decimales + "})?";
        if (!t.matches(patron)) {
            return null;
        }
        return new BigDecimal(t.replace(',', '.'));
    }

    /** Número con coma decimal y exactamente {@code decimales} decimales. */
    public static String decimal(BigDecimal v, int decimales) {
        if (v == null) {
            return "";
        }
        return v.setScale(decimales, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    /** Cifra de los balances (F-09): coma decimal, {@code decimales} decimales y espacio como separador de miles. */
    public static String miles(BigDecimal v, int decimales) {
        if (v == null) {
            return "—";
        }
        String t = v.setScale(decimales, RoundingMode.HALF_UP).abs().toPlainString();
        int punto = t.indexOf('.');
        String entero = punto < 0 ? t : t.substring(0, punto), resto = punto < 0 ? "" : "," + t.substring(punto + 1);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < entero.length(); i++) {
            if (i > 0 && (entero.length() - i) % 3 == 0) b.append(' ');
            b.append(entero.charAt(i));
        }
        return (v.signum() < 0 ? "−" : "") + b + resto;
    }
}
