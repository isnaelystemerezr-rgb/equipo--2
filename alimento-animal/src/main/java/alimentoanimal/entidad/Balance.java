package alimentoanimal.entidad;

import java.math.BigDecimal;
import java.util.List;

/**
 * Una de las Tablas 1 a 5 del informe (CUS-13): sus indicadores con el valor del período base (promedio de los
 * partes incluidos) y la meta, y el estado del cálculo (Calculada, Con errores o Sin calcular).
 */
public record Balance(int numero, String nombre, String estado, String error, List<Indicador> indicadores) {

    public static final String CALCULADA = "Calculada", CON_ERRORES = "Con errores", SIN_CALCULAR = "Sin calcular";

    /**
     * Un indicador. {@code columna} es la columna de informe_balance donde se guarda (cabezas, ugm, alimento_tn,
     * superficie_ha, produccion_tn, valor_cup o plazas); {@code pct} es el % de incremento de F-07 (null = «—»).
     */
    public record Indicador(String nombre, String columna, BigDecimal base, BigDecimal meta, BigDecimal pct) {
        public BigDecimal diferencia() {
            return meta.subtract(base);
        }
    }
}
