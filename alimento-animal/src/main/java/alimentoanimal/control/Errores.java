package alimentoanimal.control;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Errores de validación de un formulario: identificador del campo (p. ej. «2.02») y texto del mensaje.
 * Se acumulan todos para mostrarlos a la vez (sección 2.2).
 */
public final class Errores {

    private final Map<String, String> porCampo = new LinkedHashMap<>();

    /** Solo guarda el primer error de cada campo, que es el de la regla que se evalúa antes. */
    public void agregar(String campo, String texto) {
        porCampo.putIfAbsent(campo, texto);
    }

    public boolean hay() {
        return !porCampo.isEmpty();
    }

    public boolean tiene(String campo) {
        return porCampo.containsKey(campo);
    }

    public Map<String, String> todos() {
        return porCampo;
    }
}
