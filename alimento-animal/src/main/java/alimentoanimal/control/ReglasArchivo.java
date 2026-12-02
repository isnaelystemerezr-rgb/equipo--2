package alimentoanimal.control;

import alimentoanimal.entidad.Adjunto;
import alimentoanimal.entidad.TipoDocumento;
import alimentoanimal.interfaz.comun.Mensajes;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Reglas comunes de los archivos que se suben (sección 2 de la especificación; CUS-01 V-07 y CUS-04 VR-03):
 * PDF, JPG, PNG o XLSX según su contenido real, hasta MAX_MB_ADJUNTO, como máximo MAX_ADJUNTOS por parte
 * y sin nombres repetidos. Cada caso de uso pasa sus propios mensajes.
 */
public final class ReglasArchivo {

    /** El archivo listo para agregar, o el texto del error. */
    public record Revisado(Adjunto adjunto, String error) {}

    private ReglasArchivo() {}

    /**
     * @param msgInvalido mensaje con {nombre} para formato o tamaño no válidos (MSG-01-25, MSG-04-07)
     * @param msgMaximo   mensaje de demasiados archivos (MSG-01-27, MSG-04-18)
     */
    static Revisado revisar(List<Adjunto> actuales, TipoDocumento tipo, String nombre, byte[] contenido,
                            int maxArchivos, int maxMb, String msgInvalido, String msgMaximo) {
        return revisar(actuales, tipo, nombre, contenido, maxArchivos, maxMb, msgInvalido, msgMaximo, TODOS);
    }

    /** Formatos de los adjuntos del parte y de la planilla rectificada. */
    static final Set<String> TODOS = Set.of("PDF", "JPG", "PNG", "XLSX");

    /** Igual, admitiendo solo {@code formatos} (el acta firmada de CUS-10: PDF, JPG o PNG). */
    static Revisado revisar(List<Adjunto> actuales, TipoDocumento tipo, String nombre, byte[] contenido,
                            int maxArchivos, int maxMb, String msgInvalido, String msgMaximo, Set<String> formatos) {
        if (actuales.size() >= maxArchivos) {
            return new Revisado(null, Mensajes.texto(msgMaximo));
        }
        for (Adjunto a : actuales) {
            if (a.nombre().equalsIgnoreCase(nombre)) {
                return new Revisado(null, Mensajes.texto("MSG-01-12", "valor", nombre));
            }
        }
        String extension = extension(nombre, contenido);
        if (extension == null || !formatos.contains(extension) || nombre.length() > 100 || contenido.length == 0
                || contenido.length > (long) maxMb * 1024 * 1024) {
            return new Revisado(null, Mensajes.texto(msgInvalido, "nombre", nombre));
        }
        return new Revisado(new Adjunto(0, tipo, nombre, extension, contenido.length, sha256(contenido), contenido), null);
    }

    /**
     * Extensión que guarda la base (PDF, JPG, PNG o XLSX) si la del nombre coincide con el tipo real del
     * contenido (sus primeros bytes); null si no.
     */
    static String extension(String nombre, byte[] b) {
        int punto = nombre.lastIndexOf('.');
        String ext = punto < 0 ? "" : nombre.substring(punto + 1).toUpperCase(Locale.ROOT);
        boolean pdf = empieza(b, 0x25, 0x50, 0x44, 0x46);                     // %PDF
        boolean jpg = empieza(b, 0xFF, 0xD8, 0xFF);
        boolean png = empieza(b, 0x89, 0x50, 0x4E, 0x47);
        boolean zip = empieza(b, 0x50, 0x4B, 0x03, 0x04);                     // XLSX es un ZIP
        return switch (ext) {
            case "PDF" -> pdf ? "PDF" : null;
            case "JPG", "JPEG" -> jpg ? "JPG" : null;
            case "PNG" -> png ? "PNG" : null;
            case "XLSX" -> zip ? "XLSX" : null;
            default -> null;
        };
    }

    private static boolean empieza(byte[] b, int... firma) {
        if (b.length < firma.length) return false;
        for (int i = 0; i < firma.length; i++) {
            if ((b[i] & 0xFF) != firma[i]) return false;
        }
        return true;
    }

    /** Huella SHA-256 en hexadecimal (la misma que calcula la base). */
    static String sha256(byte[] contenido) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(contenido));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
