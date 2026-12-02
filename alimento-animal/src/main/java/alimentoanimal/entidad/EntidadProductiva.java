package alimentoanimal.entidad;

import java.time.LocalDateTime;

/**
 * Una entidad productiva (tabla entidad_productiva). Teléfono y correo pueden ser null. {@code creadaEn}
 * es la fecha de alta (PNT-22-02); {@code modificadaEn} es la versión que compara CUS-23 (VR-05) y es null
 * si la entidad nunca se modificó. Ambas son null en una entidad que aún no se ha guardado.
 */
public record EntidadProductiva(
        int id,
        String codigo,
        String nombre,
        String tipo,
        String municipio,
        String telefono,
        String correo,
        boolean activa,
        LocalDateTime creadaEn,
        LocalDateTime modificadaEn) {

    /** Texto del estado como se muestra: «Activa» o «Inactiva». */
    public String estado() {
        return activa ? "Activa" : "Inactiva";
    }
}
