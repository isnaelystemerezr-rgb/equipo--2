package alimentoanimal.entidad;

import java.time.LocalDate;

/**
 * Un parte cuya fecha límite cambiaría al agregar o eliminar un día no hábil (listado de VEN-30-01
 * y VEN-31-01): entidad, categoría, período, fecha límite actual y fecha límite nueva.
 */
public record PlazoAfectado(String entidad, String categoria, LocalDate periodo, LocalDate actual, LocalDate nuevo) {
}
