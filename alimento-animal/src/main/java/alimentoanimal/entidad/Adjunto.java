package alimentoanimal.entidad;

/**
 * Un archivo adjunto (tabla adjunto). Al agregarlo en el formulario lleva su contenido y la huella
 * calculada por la aplicación; al leer la lista de un parte, {@code contenido} es null (se lee aparte).
 */
public record Adjunto(long id, TipoDocumento tipo, String nombre, String extension, long tamano,
                      String hash, byte[] contenido) {}
