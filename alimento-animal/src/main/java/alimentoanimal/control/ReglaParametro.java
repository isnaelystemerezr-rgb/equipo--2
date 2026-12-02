package alimentoanimal.control;

import alimentoanimal.entidad.ParametroNormativo;

import java.math.BigDecimal;

/**
 * Decimales y rango de cada parámetro (VR-02 de CUS-28; VR-04 de CUS-27 para mostrarlo).
 * Los cinco primeros casos son los de la especificación. La base no guarda decimales ni rangos, así que
 * los parámetros que la especificación no menciona usan los rangos propuestos marcados abajo.
 */
public record ReglaParametro(int decimales, BigDecimal minimo, BigDecimal maximo) {

    private static ReglaParametro de(int decimales, String minimo, String maximo) {
        return new ReglaParametro(decimales, new BigDecimal(minimo), new BigDecimal(maximo));
    }

    public static ReglaParametro de(ParametroNormativo p) {
        String unidad = p.unidad() == null ? "" : p.unidad();
        // Especificación (CUS-28, VR-02 y VR-05)
        if ("Matriz".equals(p.grupo())) return de(2, "0.00", "100.00");
        if ("Plazos".equals(p.grupo())) return de(0, "1", "60");
        if (unidad.equals("kg/UGM/día")) return de(2, "0.01", "99.99");
        if (unidad.equals("tn/ha")) return de(2, "0.01", "500.00");
        if (unidad.equals("CUP/tn")) return de(2, "0.01", "999999.99");
        // Propuestos para los parámetros que la especificación no menciona
        if (unidad.equals("%")) return de(2, "0.00", "100.00");
        if (unidad.equals("kg") || unidad.equals("ha")) return de(0, "1", "9999");
        if (unidad.equals("días")) return de(0, "360", "366");
        if (unidad.equals("archivos")) return de(0, "1", "20");
        if (unidad.equals("MB")) return de(0, "1", "10");            // la base no admite adjuntos de más de 10 MB
        if (unidad.equals("min")) return de(0, "1", "120");
        return de(4, "0.0001", "9999999999.9999");                  // precisión de la columna valor
    }
}
