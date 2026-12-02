package alimentoanimal.entidad;

/** Un punto objetado (tabla senalamiento) y, tras CUS-04, la respuesta de la entidad. */
public record Senalamiento(int id, String seccion, String descripcion, String valorCorregido, boolean noAplica,
                           String justificacion) {}
