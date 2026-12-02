package alimentoanimal.control;

import alimentoanimal.datos.ParametroDAO;
import alimentoanimal.datos.ParteDAO;
import alimentoanimal.entidad.Balance;
import alimentoanimal.entidad.Categoria;
import alimentoanimal.entidad.Concepto;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.ParametroNormativo;
import alimentoanimal.entidad.Parte;
import alimentoanimal.entidad.Renglon;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * CUS-13 Convertir datos a balances técnicos: extensión de CUS-12 que CUS-14 activa con la validación consolidada
 * superada. No guarda nada (lo guarda CUS-14). Errores del sistema: E-1310.
 *
 * <p>Decisiones (TRAZABILIDAD): el valor base de cada indicador es la suma, entre entidades, del promedio de los partes
 * incluidos de cada entidad («Promedio 5 años anteriores»). Las Tablas 1 y 2 usan la norma del período base
 * (NORMA_KG_UGM_*_BASE) para la base y la de 4.01/4.02 para la meta, con las UGM de 4.03 (por defecto, las del
 * período base). Las Tablas 3 y 4 calculan la base con el rendimiento declarado en el parte y la meta con
 * RENDIMIENTO_*; la Tabla 5 toma como base la plantilla declarada y como meta F-08 sobre las hectáreas meta de las
 * Tablas 1 a 4. Los precios son los vigentes (PRECIO_CUP_*), para la base y para la meta.
 */
public class CtrlConvertirBalances {

    static final BigDecimal CIEN = BigDecimal.valueOf(100), MIL = BigDecimal.valueOf(1000);
    static final BigDecimal TOLERANCIA = new BigDecimal("0.1");
    private static final DateTimeFormatter MES_ANIO = DateTimeFormatter.ofPattern("MM/uuuu");

    /** Renglones de la matriz alimentaria (F-03): parámetro de la matriz, del rendimiento y del precio. */
    static final String[][] RENGLONES = {
            {"Pastos", "MATRIZ_PASTOS", "RENDIMIENTO_PASTOS", "PRECIO_CUP_PASTOS"},
            {"Forrajes", "MATRIZ_FORRAJES", "RENDIMIENTO_FORRAJES", "PRECIO_CUP_FORRAJES"},
            {"Plantas proteicas", "MATRIZ_PROTEICAS", "RENDIMIENTO_PROTEICAS", "PRECIO_CUP_PROTEICAS"},
            {"Residuos de cosecha", "MATRIZ_RESIDUOS", "RENDIMIENTO_RESIDUOS", "PRECIO_CUP_RESIDUOS"},
            {"Piensos criollos", "MATRIZ_PIENSOS", "RENDIMIENTO_PIENSOS", "PRECIO_CUP_PIENSOS"}};

    /** Metas de 4.01 a 4.03 (null = valor inicial: la norma 2030 del parámetro y las UGM del período base). */
    public record Metas(BigDecimal normaVacuno, BigDecimal normaMenor, BigDecimal ugmVacuno, BigDecimal ugmMenor) {}

    /**
     * Resultado: las cinco tablas, los partes usados, los avisos de redondeo (MSG-13-05), las normas aplicadas
     * (MSG-14-12), las metas usadas y las UGM del período base (valores iniciales de 4.03).
     */
    public record Resultado(List<Balance> tablas, int partes, List<String> ajustes, String normas, Metas metas,
                            BigDecimal ugmBaseVacuno, BigDecimal ugmBaseMenor) {
        public boolean completo() {
            return tablas.stream().allMatch(t -> t.estado().equals(Balance.CALCULADA));
        }

        public Balance tabla(int n) {
            return tablas.get(n - 1);
        }
    }

    private Map<String, ParametroNormativo> param;

    /** Pasos 4 a 21 con los partes incluidos y las metas de PNT-14-04. */
    public Resultado calcular(List<Parte> incluidos, Metas metas) throws ErrorSistema {
        try {
            param = new HashMap<>();
            for (ParametroNormativo p : ParametroDAO.todos()) {
                param.put(p.clave(), p);
            }
            Map<Categoria, Map<String, BigDecimal>> base = new HashMap<>();
            for (Categoria c : Categoria.values()) {
                base.put(c, promedios(incluidos, c));
            }
            List<String> ajustes = new ArrayList<>();
            BigDecimal ugmBaseVac = base.get(Categoria.VACUNO) == null ? null : ugm(base.get(Categoria.VACUNO), Listas.CATEGORIAS_ANIMAL);
            BigDecimal ugmBaseMen = base.get(Categoria.MENOR) == null ? null : ugm(base.get(Categoria.MENOR), Listas.ESPECIES_MENOR);
            BigDecimal normaVac = metas.normaVacuno() != null ? metas.normaVacuno() : valor("NORMA_KG_UGM_VACUNO_2030");
            BigDecimal normaMen = metas.normaMenor() != null ? metas.normaMenor() : valor("NORMA_KG_UGM_MENOR_2030");
            Metas usadas = new Metas(normaVac, normaMen, metas.ugmVacuno() != null ? metas.ugmVacuno() : ugmBaseVac,
                    metas.ugmMenor() != null ? metas.ugmMenor() : ugmBaseMen);

            List<Balance> tablas = new ArrayList<>();
            tablas.add(rumiantes(1, Categoria.VACUNO, base, Listas.CATEGORIAS_ANIMAL, "NORMA_KG_UGM_VACUNO_BASE",
                    normaVac, usadas.ugmVacuno(), incluidos, ajustes));
            tablas.add(rumiantes(2, Categoria.MENOR, base, Listas.ESPECIES_MENOR, "NORMA_KG_UGM_MENOR_BASE",
                    normaMen, usadas.ugmMenor(), incluidos, ajustes));
            tablas.add(monogastricos(3, Categoria.PORCINO, base, Listas.YUCA, Listas.BONIATO, "PRECIO_CUP_YUCA_BONIATO", incluidos));
            tablas.add(monogastricos(4, Categoria.AVICOLA, base, Listas.MAIZ, Listas.SOYA, "PRECIO_CUP_MAIZ_SOYA", incluidos));
            tablas.add(laboral(base, tablas, incluidos));
            String normas = Mensajes.texto("MSG-14-12");                                   // {base} → {meta} dos veces
            BigDecimal[] valores = {valorONulo("NORMA_KG_UGM_VACUNO_BASE"), normaVac, valorONulo("NORMA_KG_UGM_MENOR_BASE"), normaMen};
            for (int i = 0; i < valores.length; i++) {
                String marca = i % 2 == 0 ? "{base}" : "{meta}";
                int j = normas.indexOf(marca);
                normas = normas.substring(0, j) + dec(valores[i]) + normas.substring(j + marca.length());
            }
            return new Resultado(tablas, incluidos.size(), ajustes, normas, usadas, ugmBaseVac, ugmBaseMen);
        } catch (SQLException e) {
            throw new ErrorSistema("E-1310", e);
        }
    }

    private static String dec(BigDecimal v) {
        return Formato.miles(v, 2);
    }

    // ------------------------------------------------------------------ datos de los partes

    /**
     * Valor de cada concepto en el período base: por entidad, el promedio de sus partes incluidos de la categoría;
     * luego la suma entre entidades. Cabezas y plantilla vienen en «cantidad»; los cultivos, como «CONCEPTO_HA» y
     * «CONCEPTO_TN» (la producción declarada, o superficie × rendimiento declarado si no la declara). null si la
     * categoría no tiene partes incluidos (CA-06).
     */
    static Map<String, BigDecimal> promedios(List<Parte> incluidos, Categoria c) throws SQLException {
        Map<Integer, List<Map<String, BigDecimal>>> porEntidad = new LinkedHashMap<>();
        for (Parte p : incluidos) {
            if (p.categoria() != c) continue;
            Map<String, BigDecimal> v = new HashMap<>();
            for (Renglon r : ParteDAO.renglones(p.id())) {
                if (r.cantidad() != null) v.merge(r.concepto(), r.cantidad(), BigDecimal::add);
                if (r.superficie() != null) {
                    v.merge(r.concepto() + "_HA", r.superficie(), BigDecimal::add);
                    BigDecimal tn = r.produccion() != null ? r.produccion()
                            : r.rendimiento() != null ? r.superficie().multiply(r.rendimiento()) : BigDecimal.ZERO;
                    v.merge(r.concepto() + "_TN", tn, BigDecimal::add);
                }
            }
            porEntidad.computeIfAbsent(p.idEntidad(), k -> new ArrayList<>()).add(v);
        }
        if (porEntidad.isEmpty()) return null;
        Map<String, BigDecimal> total = new HashMap<>();
        for (List<Map<String, BigDecimal>> partes : porEntidad.values()) {
            Map<String, BigDecimal> suma = new HashMap<>();
            partes.forEach(m -> m.forEach((k, x) -> suma.merge(k, x, BigDecimal::add)));
            BigDecimal n = BigDecimal.valueOf(partes.size());
            suma.forEach((k, x) -> total.merge(k, x.divide(n, 6, RoundingMode.HALF_UP), BigDecimal::add));
        }
        return total;
    }

    private static BigDecimal de(Map<String, BigDecimal> m, String clave) {
        BigDecimal v = m.get(clave);
        return v == null ? BigDecimal.ZERO : v;
    }

    /** F-01: UGM = Σ (cabezas × peso vivo medio) ÷ PESO_UGM_KG, 2 decimales. */
    private BigDecimal ugm(Map<String, BigDecimal> cabezas, List<Concepto> conceptos) {
        BigDecimal kg = BigDecimal.ZERO;
        for (Concepto c : conceptos) {
            BigDecimal peso = valorONulo("PESO_MEDIO_" + c.codigo());
            if (peso != null) kg = kg.add(de(cabezas, c.codigo()).multiply(peso));
        }
        BigDecimal ugm = valorONulo("PESO_UGM_KG");
        return ugm == null || ugm.signum() == 0 ? BigDecimal.ZERO : kg.divide(ugm, 2, RoundingMode.HALF_UP);
    }

    // ------------------------------------------------------------------ parámetros (paso 6)

    private BigDecimal valorONulo(String clave) {
        ParametroNormativo p = param.get(clave);
        return p == null ? null : p.valor();
    }

    private BigDecimal valor(String clave) {
        BigDecimal v = valorONulo(clave);
        return v == null ? BigDecimal.ZERO : v;
    }

    /** MSG-13-02 / MSG-13-04 del primer parámetro que falta o está fuera de rango, o null. */
    private String invalido(String... claves) {
        for (String clave : claves) {
            ParametroNormativo p = param.get(clave);
            if (p == null) return Mensajes.texto("MSG-13-02", "nombre", clave);
            ReglaParametro r = ReglaParametro.de(p);
            if (p.valor().compareTo(r.minimo()) < 0 || p.valor().compareTo(r.maximo()) > 0) {
                if (clave.startsWith("NORMA_")) {
                    return Mensajes.texto("MSG-13-04", "año", clave.endsWith("BASE") ? "base" : "2030",
                            "mín", Formato.decimal(r.minimo(), 2), "máx", Formato.decimal(r.maximo(), 2));
                }
                return Mensajes.texto("MSG-13-02", "nombre", clave);
            }
        }
        return null;
    }

    /** MSG-13-10 si un rendimiento es 0 o nulo; MSG-13-03 si falta un precio (CA-02, CA-03). */
    private String rendimientoOPrecio(String cultivo, String rendimiento, String precio) {
        BigDecimal r = valorONulo(rendimiento);
        if (r == null || r.signum() == 0) return Mensajes.texto("MSG-13-10", "cultivo", cultivo);
        BigDecimal p = valorONulo(precio);
        if (p == null || p.signum() == 0) {
            return Mensajes.texto("MSG-13-03", "cultivo", cultivo, "aaaa", String.valueOf(valor("ANIO_META").intValue()));
        }
        return null;
    }

    private Balance sinPartes(int n, Categoria c, List<Parte> incluidos) {
        String periodo = incluidos.isEmpty() ? "" : MES_ANIO.format(incluidos.get(0).periodo());
        return new Balance(n, nombreTabla(n), Balance.SIN_CALCULAR,
                Mensajes.texto("MSG-13-09", "categoría", c.nombre, "mm/aaaa", periodo), List.of());
    }

    public static String nombreTabla(int n) {
        return switch (n) {
            case 1 -> "Tabla 1 – Vacuno";
            case 2 -> "Tabla 2 – Ganado menor";
            case 3 -> "Tabla 3 – Pienso porcino";
            case 4 -> "Tabla 4 – Pienso avícola";
            default -> "Tabla 5 – Fuerza laboral";
        };
    }

    // ------------------------------------------------------------------ Tablas 1 y 2 (F-01 a F-05)

    private Balance rumiantes(int n, Categoria c, Map<Categoria, Map<String, BigDecimal>> base, List<Concepto> conceptos,
                              String normaBase, BigDecimal normaMeta, BigDecimal ugmMeta, List<Parte> incluidos,
                              List<String> ajustes) {
        if (base.get(c) == null) return sinPartes(n, c, incluidos);
        List<String> claves = new ArrayList<>(List.of("PESO_UGM_KG", "DIAS_ANIO", "MARGEN_RESERVA_PCT", normaBase));
        for (Concepto x : conceptos) claves.add("PESO_MEDIO_" + x.codigo());
        for (String[] r : RENGLONES) claves.add(r[1]);
        String error = invalido(claves.toArray(String[]::new));
        for (int i = 0; error == null && i < RENGLONES.length; i++) {
            error = rendimientoOPrecio(RENGLONES[i][0], RENGLONES[i][2], RENGLONES[i][3]);
        }
        if (error != null) return new Balance(n, nombreTabla(n), Balance.CON_ERRORES, error, List.of());

        BigDecimal ugmBase = ugm(base.get(c), conceptos);
        Componentes b = componentes(ugmBase, valor(normaBase), ajustes, "base");
        Componentes m = componentes(ugmMeta, normaMeta, ajustes, "meta");
        List<Balance.Indicador> ind = new ArrayList<>();
        ind.add(indice("UGM", "ugm", ugmBase, ugmMeta));
        ind.add(indice("Alimento total (tn)", "alimento_tn", b.total, m.total));
        for (int i = 0; i < RENGLONES.length; i++) {
            ind.add(indice(RENGLONES[i][0] + " (tn)", "alimento_tn", b.tn[i], m.tn[i]));
        }
        ind.add(indice("Superficie total (ha)", "superficie_ha", b.ha, m.ha));
        ind.add(indice("Valor total (CUP)", "valor_cup", b.valor, m.valor));
        return new Balance(n, nombreTabla(n), Balance.CALCULADA, null, ind);
    }

    /** Alimento total y su reparto por renglón con superficie y valor. */
    private static final class Componentes {
        BigDecimal total, ha = BigDecimal.ZERO, valor = BigDecimal.ZERO;
        BigDecimal[] tn = new BigDecimal[RENGLONES.length];
    }

    /** F-02 a F-05 para unas UGM y una norma. */
    private Componentes componentes(BigDecimal ugm, BigDecimal norma, List<String> ajustes, String cual) {
        Componentes k = new Componentes();
        BigDecimal reserva = BigDecimal.ONE.add(valor("MARGEN_RESERVA_PCT").divide(CIEN, 6, RoundingMode.HALF_UP));
        k.total = ugm.multiply(norma).multiply(valor("DIAS_ANIO")).divide(MIL, 6, RoundingMode.HALF_UP)
                .multiply(reserva).setScale(1, RoundingMode.HALF_UP);                                         // F-02
        BigDecimal suma = BigDecimal.ZERO;
        int mayor = 0;
        for (int i = 0; i < RENGLONES.length; i++) {
            k.tn[i] = k.total.multiply(valor(RENGLONES[i][1])).divide(CIEN, 1, RoundingMode.HALF_UP);          // F-03
            suma = suma.add(k.tn[i]);
            if (k.tn[i].compareTo(k.tn[mayor]) > 0) mayor = i;
        }
        BigDecimal dif = k.total.subtract(suma);
        if (dif.signum() != 0 && dif.abs().compareTo(TOLERANCIA) <= 0) {                                       // paso 10
            k.tn[mayor] = k.tn[mayor].add(dif);
            ajustes.add(Mensajes.texto("MSG-13-05", "x", Formato.decimal(dif.abs(), 1), "concepto",
                    "Total alimento (" + cual + ")", "t", "0,1"));
        }
        for (int i = 0; i < RENGLONES.length; i++) {
            k.ha = k.ha.add(k.tn[i].divide(valor(RENGLONES[i][2]), 1, RoundingMode.HALF_UP));                  // F-04
            k.valor = k.valor.add(k.tn[i].multiply(valor(RENGLONES[i][3])).setScale(0, RoundingMode.HALF_UP)); // F-05
        }
        return k;
    }

    /** F-07 (a): índice = meta ÷ base × 100, 1 decimal; null («—») si la base es 0. */
    static Balance.Indicador indice(String nombre, String columna, BigDecimal base, BigDecimal meta) {
        BigDecimal pct = base.signum() == 0 ? null : meta.multiply(CIEN).divide(base, 1, RoundingMode.HALF_UP);
        return new Balance.Indicador(nombre, columna, base, meta, pct);
    }

    /** F-07 (b): (meta − base) ÷ meta × 100, 1 decimal; null («—») si la meta es 0. */
    static Balance.Indicador incremento(String nombre, String columna, BigDecimal base, BigDecimal meta) {
        BigDecimal pct = meta.signum() == 0 ? null
                : meta.subtract(base).multiply(CIEN).divide(meta, 1, RoundingMode.HALF_UP);
        return new Balance.Indicador(nombre, columna, base, meta, pct);
    }

    // ------------------------------------------------------------------ Tablas 3 y 4 (F-06)

    private Balance monogastricos(int n, Categoria c, Map<Categoria, Map<String, BigDecimal>> base, Concepto a, Concepto b,
                                  String precio, List<Parte> incluidos) {
        Map<String, BigDecimal> v = base.get(c);
        if (v == null) return sinPartes(n, c, incluidos);
        String error = rendimientoOPrecio(a.nombre(), "RENDIMIENTO_" + a.codigo(), precio);
        if (error == null) error = rendimientoOPrecio(b.nombre(), "RENDIMIENTO_" + b.codigo(), precio);
        if (error != null) return new Balance(n, nombreTabla(n), Balance.CON_ERRORES, error, List.of());
        List<Balance.Indicador> ind = new ArrayList<>();
        BigDecimal tnBase = BigDecimal.ZERO, tnMeta = BigDecimal.ZERO;
        for (Concepto x : List.of(a, b)) {
            BigDecimal ha = de(v, x.codigo() + "_HA").setScale(2, RoundingMode.HALF_UP);
            BigDecimal tb = de(v, x.codigo() + "_TN").setScale(2, RoundingMode.HALF_UP);
            BigDecimal tm = ha.multiply(valor("RENDIMIENTO_" + x.codigo())).setScale(2, RoundingMode.HALF_UP);
            ind.add(incremento(x.nombre() + " (ha)", "superficie_ha", ha, ha));
            ind.add(incremento(x.nombre() + " (tn)", "produccion_tn", tb, tm));
            tnBase = tnBase.add(tb);
            tnMeta = tnMeta.add(tm);
        }
        ind.add(incremento("Total (tn)", "produccion_tn", tnBase, tnMeta));
        BigDecimal p = valor(precio);
        ind.add(incremento("Valor (CUP)", "valor_cup", tnBase.multiply(p).setScale(0, RoundingMode.HALF_UP),
                tnMeta.multiply(p).setScale(0, RoundingMode.HALF_UP)));
        return new Balance(n, nombreTabla(n), Balance.CALCULADA, null, ind);
    }

    // ------------------------------------------------------------------ Tabla 5 (F-08)

    private Balance laboral(Map<Categoria, Map<String, BigDecimal>> base, List<Balance> tablas, List<Parte> incluidos) {
        Map<String, BigDecimal> v = base.get(Categoria.LABORAL);
        if (v == null) return sinPartes(5, Categoria.LABORAL, incluidos);
        String error = invalido("HA_POR_UNIV", "HA_POR_TECNICO", "HA_POR_OBRERO");
        if (error != null) return new Balance(5, nombreTabla(5), Balance.CON_ERRORES, error, List.of());
        BigDecimal ha = BigDecimal.ZERO;                       // hectáreas meta de las Tablas 1 a 4
        for (Balance t : tablas) {
            for (Balance.Indicador x : t.indicadores()) {
                if (x.columna().equals("superficie_ha")) ha = ha.add(x.meta());
            }
        }
        List<Balance.Indicador> ind = new ArrayList<>();
        ind.add(incremento("Universitarios", "plazas", entero(v, "UNIVERSITARIOS"), techo(ha, "HA_POR_UNIV")));
        ind.add(incremento("Técnicos medios", "plazas", entero(v, "TECNICOS"), techo(ha, "HA_POR_TECNICO")));
        ind.add(indice("Obreros calificados", "plazas", entero(v, "OBREROS_CALIF"), techo(ha, "HA_POR_OBRERO")));
        return new Balance(5, nombreTabla(5), Balance.CALCULADA, null, ind);
    }

    private static BigDecimal entero(Map<String, BigDecimal> v, String clave) {
        return de(v, clave).setScale(0, RoundingMode.HALF_UP);
    }

    private BigDecimal techo(BigDecimal ha, String clave) {
        return ha.divide(valor(clave), 0, RoundingMode.CEILING);
    }
}
