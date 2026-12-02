package alimentoanimal.control;

import alimentoanimal.entidad.Categoria;
import alimentoanimal.entidad.Concepto;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.Parcela;
import alimentoanimal.entidad.Superficies;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Qué superficies del parte se inspeccionan y se ajustan en cada categoría (decisión acordada): vacuno, sus
 * cultivos (pastos, forrajes, plantas proteicas, otros); porcino y avícola, sus siembras (yuca, boniato, maíz,
 * soya); ganado menor, los bancos de proteína y de forraje; fuerza laboral, el incremento de hectáreas
 * agrícolas. Es también la lista «Cultivo/uso» de las parcelas de CUS-09.
 */
public final class SuperficiesParte {

    private SuperficiesParte() {}

    public static List<Concepto> cultivos(Categoria c) {
        return switch (c) {
            case VACUNO -> Listas.CULTIVOS_VACUNO;
            case PORCINO, AVICOLA -> List.of(Listas.YUCA, Listas.BONIATO, Listas.MAIZ, Listas.SOYA);
            case MENOR -> List.of(new Concepto("PROTEICAS", "Bancos de proteína"), new Concepto("FORRAJES", "Bancos de forraje"));
            case LABORAL -> List.of(new Concepto("OTROS_CULTIVOS", "Áreas agrícolas (incremento)"));
        };
    }

    /** El cultivo o uso de la categoría con ese código (el código si no es de la categoría). */
    public static Concepto cultivo(Categoria c, String codigo) {
        for (Concepto x : cultivos(c)) {
            if (x.codigo().equals(codigo)) return x;
        }
        return new Concepto(codigo, codigo);
    }

    /**
     * Parcelas que se proponen en 6.06 (CUS-09, paso 5): una por cada superficie declarada mayor que 0, con el
     * nombre del cultivo o uso y su superficie.
     */
    public static List<Parcela> propuestas(Categoria c, Superficies s) {
        List<Parcela> r = new ArrayList<>();
        for (Concepto x : cultivos(c)) {
            BigDecimal ha = s.porCultivo().get(x.codigo());
            if (ha != null && ha.signum() > 0) r.add(Parcela.nueva(x.nombre(), x.codigo(), ha));
        }
        return r;
    }

    /** Superficie declarada de un cultivo (0 si el parte no la tiene). */
    static BigDecimal de(Map<String, BigDecimal> m, String cultivo) {
        BigDecimal v = m.get(cultivo);
        return v == null ? BigDecimal.ZERO : v;
    }
}
