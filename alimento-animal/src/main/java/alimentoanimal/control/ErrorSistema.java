package alimentoanimal.control;

/**
 * Falla al leer o guardar (base de datos caída, error inesperado). Lleva el código que muestran
 * los mensajes MSG-NN-92: «E-» + número del CUS + número de la operación (p. ej. E-2101 = guardar en CUS-21).
 */
public class ErrorSistema extends Exception {

    private final String codigo;

    public ErrorSistema(String codigo, Throwable causa) {
        super(codigo, causa);
        this.codigo = codigo;
        // Queda en la consola para el área de informática; al usuario solo se le muestra el código.
        System.err.println("[" + codigo + "] " + causa);
        causa.printStackTrace();
    }

    public String codigo() {
        return codigo;
    }
}
