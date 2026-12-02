package alimentoanimal.app;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Datos de instalación leídos de config.properties (servidor de la BD y del Directorio Activo,
 * nombres de los grupos del DA y espera máxima). No se editan desde ninguna pantalla (C32.9).
 */
public final class Configuracion {

    private static Properties valores;

    private Configuracion() {}

    public static void cargar(Path archivo) throws IOException {
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(archivo);
             InputStreamReader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            p.load(r);
        }
        valores = p;
    }

    public static String texto(String clave) {
        String v = valores.getProperty(clave);
        if (v == null || v.isBlank()) {
            throw new IllegalStateException("Falta «" + clave + "» en config.properties");
        }
        return v.trim();
    }

    /** Valor de una clave que puede faltar o estar vacía (devuelve null). */
    public static String opcional(String clave) {
        String v = valores == null ? null : valores.getProperty(clave);
        return v == null || v.isBlank() ? null : v.trim();
    }

    public static int entero(String clave) {
        return Integer.parseInt(texto(clave));
    }
}
