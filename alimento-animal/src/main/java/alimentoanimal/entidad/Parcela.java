package alimentoanimal.entidad;

import java.math.BigDecimal;

/**
 * Una fila de parcela_inspeccion: la parcela que se mide (CUS-09), su medición en el acta (CUS-10) y la base
 * del ajuste (CUS-11). {@code cultivo} es el código de la base (PASTOS, YUCA…). Una parcela agregada a mano en
 * CUS-09 tiene declarada 0, porque el parte no la declaró (decisión acordada).
 */
public record Parcela(int id, String nombre, String cultivo, BigDecimal declarada, BigDecimal medida, String metodo,
                      String observacion) {

    /** Parcela por programar (aún sin identificador ni medición). */
    public static Parcela nueva(String nombre, String cultivo, BigDecimal declarada) {
        return new Parcela(0, nombre, cultivo, declarada, null, null, null);
    }

    /** Medida − declarada, o null si aún no se midió. */
    public BigDecimal diferencia() {
        return medida == null ? null : medida.subtract(declarada);
    }
}
