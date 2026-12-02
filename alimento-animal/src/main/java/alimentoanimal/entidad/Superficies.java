package alimentoanimal.entidad;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Superficies del parte que se inspeccionan, por cultivo o uso (código de la base → ha), y los datos del
 * detalle que limitan su ajuste: las hectáreas de bancos locales usadas en ganado menor (no pueden superar los
 * bancos de proteína) y el incremento de instalaciones en fuerza laboral (si es 0, las hectáreas deben ser > 0).
 */
public record Superficies(Map<String, BigDecimal> porCultivo, BigDecimal bancosLocalesUsadas, Integer instalaciones) {

    public BigDecimal total() {
        return porCultivo.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
