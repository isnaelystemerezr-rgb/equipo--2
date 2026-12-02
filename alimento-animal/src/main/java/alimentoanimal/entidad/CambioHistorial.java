package alimentoanimal.entidad;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Una fila de PNT-29-02: un cambio de parámetro (vista v_historial_parametro) o un alta o baja de día
 * no hábil (vista v_historial_dia_no_habil). Los valores ya vienen como texto para mostrar:
 * en la matriz, los cinco porcentajes juntos; en los días no hábiles, la acción y la fecha.
 */
public record CambioHistorial(
        LocalDateTime fechaHora,
        String parametro,
        String anterior,
        String nuevo,
        LocalDate vigenteDesde,
        String usuario,
        String motivo) {
}
