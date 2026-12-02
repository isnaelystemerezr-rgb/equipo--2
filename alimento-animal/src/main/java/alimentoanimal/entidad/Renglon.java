package alimentoanimal.entidad;

import java.math.BigDecimal;

/**
 * Una fila de parte_renglon: según la categoría se llenan unas columnas u otras (cabezas en
 * {@code cantidad}; superficie, rendimiento, producción y precio de un cultivo; plantilla, plazas y
 * especialidades de un nivel laboral). Las que no aplican son null.
 */
public record Renglon(
        String concepto,
        BigDecimal cantidad,
        BigDecimal superficie,
        BigDecimal rendimiento,
        BigDecimal produccion,
        BigDecimal precio,
        Integer plazas,
        String especialidades) {

    /** Cabezas de una categoría de animal o especie (2.01, 3.01). */
    public static Renglon cabezas(String concepto, BigDecimal cabezas) {
        return new Renglon(concepto, cabezas, null, null, null, null, null, null);
    }

    /** Cultivo con superficie y rendimiento; producción y precio pueden ser null (2.02, 4.01-4.06, 5.01-5.08). */
    public static Renglon cultivo(String concepto, BigDecimal superficie, BigDecimal rendimiento,
                                  BigDecimal produccion, BigDecimal precio) {
        return new Renglon(concepto, null, superficie, rendimiento, produccion, precio, null, null);
    }

    /** Nivel laboral: plantilla base, plazas solicitadas y especialidades (6.01-6.03). */
    public static Renglon nivel(String concepto, BigDecimal plantilla, int plazas, String especialidades) {
        return new Renglon(concepto, plantilla, null, null, null, null, plazas, especialidades);
    }
}
