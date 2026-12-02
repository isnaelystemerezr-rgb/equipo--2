package alimentoanimal.entidad;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Un parámetro normativo (tabla parametro_normativo, vista v_parametro_vigente) con su valor vigente
 * (el de mayor «vigente desde» ≤ hoy) y, si existe, el valor programado (vigencia posterior a hoy).
 * {@code ultimaVigencia} es la mayor «vigente desde» registrada (un cambio nuevo debe ser posterior, VR-04 de
 * CUS-28) y {@code version} la fecha de registro del último cambio, para detectar cambios de otro usuario.
 */
public record ParametroNormativo(
        String clave,
        String grupo,
        String nombre,
        String unidad,
        BigDecimal valor,
        LocalDate vigenteDesde,
        BigDecimal valorProgramado,
        LocalDate programadoDesde,
        LocalDate ultimaVigencia,
        LocalDateTime version) {
}
