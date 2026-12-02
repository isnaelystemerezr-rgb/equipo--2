package alimentoanimal.interfaz.comun;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * Catálogo de mensajes MSG-NN-nn y títulos de ventanas VEN-NN-nn (sección 2.2 de la especificación).
 * Los textos están en mensajes.properties, copiados de la especificación; los {datos} se completan aquí.
 */
public final class Mensajes {

    private static final Properties TEXTOS = new Properties();

    static {
        try (InputStream in = Mensajes.class.getResourceAsStream("/alimentoanimal/mensajes.properties");
             InputStreamReader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            TEXTOS.load(r);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Mensajes() {}

    public static boolean existe(String id) {
        return TEXTOS.containsKey(id);
    }

    /**
     * Texto del mensaje con sus datos. Los datos van en pares nombre, valor:
     * texto("MSG-21-11", "código", "EP-00004") completa «{código}».
     */
    public static String texto(String id, Object... datos) {
        String t = TEXTOS.getProperty(id);
        if (t == null) {
            throw new IllegalArgumentException("Mensaje no definido: " + id);
        }
        for (int i = 0; i + 1 < datos.length; i += 2) {
            t = t.replace("{" + datos[i] + "}", String.valueOf(datos[i + 1]));
        }
        return t;
    }

    /** Error | Advertencia | Información | Confirmación. */
    public static String tipo(String id) {
        return TEXTOS.getProperty(id + ".tipo", "Información");
    }

    /** Título de una ventana emergente VEN-NN-nn. */
    public static String ventana(String id) {
        return TEXTOS.getProperty(id, id);
    }
}
