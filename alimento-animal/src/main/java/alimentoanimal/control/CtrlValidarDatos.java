package alimentoanimal.control;

import alimentoanimal.datos.Conexion;
import alimentoanimal.datos.InformeDAO;
import alimentoanimal.datos.ParametroDAO;
import alimentoanimal.datos.ParteDAO;
import alimentoanimal.entidad.Categoria;
import alimentoanimal.entidad.DetalleParte;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.ParametroNormativo;
import alimentoanimal.entidad.Parte;
import alimentoanimal.entidad.Renglon;
import alimentoanimal.entidad.Rol;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * CUS-12 Validar datos, ámbito «parte» (lo incluye CUS-02 al confirmar «Verificado») y ámbito «consolidado» (lo
 * incluye CUS-14 con los partes incluidos en el informe, una fila por regla y categoría).
 *
 * <p>Las reglas se aplican con los datos que guardan CUS-01 y la base (decisión acordada): V-B con el
 * rango global de rendimientos, V-C exige que lo contratado cubra lo sembrado (como RN-05), V-D y V-E
 * revisan la matriz y los factores. V-A y V-F se muestran como «No aplica» en el ámbito parte, porque
 * CUS-01 no captura totales declarados y el parte que se verifica aún no está «Verificado».
 * No modifica ningún dato: solo devuelve el resultado. Errores del sistema: E-1201.
 */
public class CtrlValidarDatos {

    static final BigDecimal REND_MIN = new BigDecimal("0.01");
    static final BigDecimal REND_MAX = new BigDecimal("500.00");
    static final BigDecimal CIEN = new BigDecimal("100.00");

    /** Parámetros del paso 4 que existen en la base (los pesos medios y los rangos por cultivo no existen). */
    static final List<String> FACTORES = List.of("PESO_UGM_KG", "NORMA_KG_UGM_VACUNO_2030", "NORMA_KG_UGM_MENOR_2030");

    private static final DateTimeFormatter MES_ANIO = DateTimeFormatter.ofPattern("MM/uuuu");

    /** Una fila de la tabla 1.02. {@code cumple} es null cuando la regla no aplica al ámbito. */
    public record Comprobacion(String regla, String nombre, String esperado, String calculado, Boolean cumple,
                               List<String> mensajes) {
        public String resultado() {
            return cumple == null ? "No aplica" : cumple ? "Cumple" : "No cumple";
        }
    }

    /**
     * Resultado de la validación. Si falta un parámetro o está fuera de rango, {@code parametro} trae el
     * texto de MSG-12-03 o MSG-12-10 y no hay filas (CA-02).
     */
    public record Validacion(String ambito, List<Comprobacion> filas, String parametro) {
        public int evaluadas() {
            return (int) filas.stream().filter(f -> f.cumple() != null).count();
        }

        public int discrepancias() {
            return (int) filas.stream().filter(f -> Boolean.FALSE.equals(f.cumple())).count();
        }

        public List<String> mensajes() {
            List<String> m = new ArrayList<>();
            filas.forEach(f -> m.addAll(f.mensajes()));
            return m;
        }
    }

    /** Paso 2 (V-G): el ámbito parte es del Especialista. */
    public static boolean tienePermisoParte(String opcion) {
        return Autorizacion.tieneRol(Rol.ESPECIALISTA, opcion);
    }

    /** Pasos 3 a 15 con el ámbito «parte». */
    public Validacion validarParte(Parte p) throws ErrorSistema {
        String ambito = "Parte " + p.numero() + " · " + p.categoria().nombre + " · " + MES_ANIO.format(p.periodo());
        try {
            Map<String, ParametroNormativo> param = new HashMap<>();
            for (ParametroNormativo x : ParametroDAO.todos()) {
                param.put(x.clave(), x);
            }
            String falta = parametroInvalido(param);                                             // paso 5
            if (falta != null) {
                return new Validacion(ambito, List.of(), falta);
            }
            DetalleParte d = ParteDAO.detalle(p.id(), p.categoria());                              // paso 8
            List<Renglon> renglones = ParteDAO.renglones(p.id());
            List<Comprobacion> filas = new ArrayList<>();
            filas.add(new Comprobacion("V-A", "Consistencia algebraica (RN-14)", "—", "—", null, List.of()));
            filas.add(rendimientos(renglones));
            filas.add(contratacion(p, d, renglones));
            filas.add(matriz(param));
            filas.add(factores(param));
            filas.add(new Comprobacion("V-F", "Partes verificados", "—", "—", null, List.of()));
            return new Validacion(ambito, filas, null);
        } catch (SQLException e) {
            throw new ErrorSistema("E-1201", e);
        }
    }

    /**
     * CUS-11 (VR-04) incluye CUS-12 en el ámbito parte con los datos ajustados, regla V-A: la suma de las
     * superficies por cultivo debe igualar el total del parte, que es el total anterior más la diferencia
     * medida en cada parcela del acta.
     */
    public static Comprobacion consistenciaAjuste(BigDecimal sumaPorCultivo, BigDecimal totalParte) {
        String suma = Formato.decimal(sumaPorCultivo, 2), total = Formato.decimal(totalParte, 2);
        boolean cumple = sumaPorCultivo.compareTo(totalParte) == 0;
        return new Comprobacion("V-A", "Consistencia algebraica (RN-14)", total + " ha", suma + " ha", cumple,
                cumple ? List.of() : List.of("la suma de superficies por cultivo (" + suma
                        + " ha) no coincide con el total del parte (" + total + " ha)"));
    }

    /** Paso 5: el primer parámetro que falta o está fuera de su rango (MSG-12-03 o MSG-12-10), o null. */
    static String parametroInvalido(Map<String, ParametroNormativo> param) {
        List<String> claves = new ArrayList<>(FACTORES);
        claves.addAll(Listas.MATRIZ);
        for (String clave : claves) {
            ParametroNormativo p = param.get(clave);
            ReglaParametro regla = p == null ? null : ReglaParametro.de(p);
            boolean valido = p != null && p.valor().compareTo(regla.minimo()) >= 0 && p.valor().compareTo(regla.maximo()) <= 0;
            if (valido) {
                continue;
            }
            if (clave.startsWith("NORMA_") && p != null) {
                return Mensajes.texto("MSG-12-10", "año", "2030", "mín", Formato.decimal(regla.minimo(), 2),
                        "máx", Formato.decimal(regla.maximo(), 2));
            }
            return Mensajes.texto("MSG-12-03", "nombre", clave);
        }
        return null;
    }

    /** V-B: cada rendimiento declarado entre 0,01 y 500,00 tn/ha. No aplica si el parte no tiene cultivos. */
    static Comprobacion rendimientos(List<Renglon> renglones) {
        List<String> valores = new ArrayList<>();
        List<String> mensajes = new ArrayList<>();
        for (Renglon r : renglones) {
            if (r.rendimiento() == null) {
                continue;
            }
            String cultivo = Listas.nombreConcepto(r.concepto());
            valores.add(cultivo + " " + Formato.decimal(r.rendimiento(), 2));
            if (r.rendimiento().compareTo(REND_MIN) < 0 || r.rendimiento().compareTo(REND_MAX) > 0) {
                mensajes.add("V-B: " + Mensajes.texto("MSG-12-08", "cultivo", cultivo, "r",
                        Formato.decimal(r.rendimiento(), 2), "mín", "0,01", "máx", "500,00"));
            }
        }
        String nombre = "Rendimientos en rango";
        if (valores.isEmpty()) {
            return new Comprobacion("V-B", nombre, "—", "—", null, List.of());
        }
        return new Comprobacion("V-B", nombre, "0,01 a 500,00 tn/ha", String.join("; ", valores),
                mensajes.isEmpty(), mensajes);
    }

    /** V-C: solo porcino; hectáreas contratadas ÷ sembradas × 100 debe cubrir el 100,00 %. */
    static Comprobacion contratacion(Parte p, DetalleParte d, List<Renglon> renglones) {
        String nombre = "Contratación 100 % (RN-05)";
        if (p.categoria() != Categoria.PORCINO) {
            return new Comprobacion("V-C", nombre, "—", "—", null, List.of());
        }
        BigDecimal sembradas = BigDecimal.ZERO;
        for (Renglon r : renglones) {
            if (r.superficie() != null) sembradas = sembradas.add(r.superficie());
        }
        BigDecimal contratadas = ((DetalleParte.Pienso) d).haContratadas();
        BigDecimal pct = sembradas.signum() == 0 ? BigDecimal.ZERO
                : contratadas.multiply(BigDecimal.valueOf(100)).divide(sembradas, 2, RoundingMode.HALF_UP);
        boolean cumple = sembradas.signum() > 0 && pct.compareTo(CIEN) >= 0;
        List<String> m = cumple ? List.of() : List.of("V-C: " + Mensajes.texto("MSG-12-07", "entidad", p.entidad(),
                "y", Formato.decimal(contratadas, 2), "z", Formato.decimal(sembradas, 2)));
        return new Comprobacion("V-C", nombre, "100,00 %", Formato.decimal(pct, 2) + " %", cumple, m);
    }

    /** V-D: la suma de los cinco porcentajes de la matriz debe ser 100,00 %. */
    static Comprobacion matriz(Map<String, ParametroNormativo> param) {
        BigDecimal suma = BigDecimal.ZERO;
        for (String clave : Listas.MATRIZ) {
            suma = suma.add(param.get(clave).valor());
        }
        suma = suma.setScale(2, RoundingMode.HALF_UP);
        boolean cumple = suma.compareTo(CIEN) == 0;
        List<String> m = cumple ? List.of() : List.of("V-D: " + Mensajes.texto("MSG-12-06", "x", Formato.decimal(suma, 2)));
        return new Comprobacion("V-D", "Matriz alimentaria", "100,00 %", Formato.decimal(suma, 2) + " %", cumple, m);
    }

    /**
     * V-E: los factores que usa el cálculo son los de CUS-26 a CUS-28 y están en su rango (ya comprobado
     * en el paso 5). La comparación de UGM por pesos medios no se hace: la base no guarda pesos medios.
     */
    static Comprobacion factores(Map<String, ParametroNormativo> param) {
        String valores = "1 UGM = " + Formato.decimal(param.get("PESO_UGM_KG").valor(), 0) + " kg; normas 2030: vacuno "
                + Formato.decimal(param.get("NORMA_KG_UGM_VACUNO_2030").valor(), 2) + ", menor "
                + Formato.decimal(param.get("NORMA_KG_UGM_MENOR_2030").valor(), 2) + " kg/UGM/día";
        return new Comprobacion("V-E", "Factores aprobados (RN-13)", "Factores de CUS-26 a CUS-28 en rango", valores,
                true, List.of());
    }

    /** Paso 2 (V-G): el ámbito consolidado es del Coordinador. */
    public static boolean tienePermisoConsolidado(String opcion) {
        return Autorizacion.tieneRol(Rol.COORDINADOR, opcion);
    }

    /**
     * Pasos 3 a 15 con el ámbito «consolidado»: para cada categoría con partes incluidos evalúa V-A a V-F.
     * V-A compara la suma que hace el sistema parte a parte con el total consolidado que calcula la base;
     * V-F exige que no queden partes del período sin verificar en la categoría (MSG-12-11).
     */
    public Validacion validarConsolidado(List<Parte> incluidos, int desde, int hasta) throws ErrorSistema {
        try {
            return Conexion.consultar(con -> validarConsolidado(con, incluidos, desde, hasta));
        } catch (SQLException e) {
            throw new ErrorSistema("E-1201", e);
        }
    }

    /** Validación con la misma conexión y transacción que el cierre de CUS-14. */
    public Validacion validarConsolidado(Connection con, List<Parte> incluidos, int desde, int hasta) throws SQLException {
        String ambito = "Consolidado · período " + desde + "–" + hasta + " · " + incluidos.size() + " partes incluidos";
        Map<String, ParametroNormativo> param = new HashMap<>();
        for (ParametroNormativo x : ParametroDAO.todos(con)) {
                param.put(x.clave(), x);
            }
            String falta = parametroInvalido(param);
            if (falta != null) {
                return new Validacion(ambito, List.of(), falta);
            }
            List<Comprobacion> filas = new ArrayList<>();
            for (Categoria c : Categoria.values()) {
                List<Parte> partes = incluidos.stream().filter(p -> p.categoria() == c).toList();
                if (partes.isEmpty()) {
                    continue;
                }
                String sufijo = " – " + c.nombre;
                List<Renglon> todos = new ArrayList<>();
                List<String> contratos = new ArrayList<>();
                List<String> mensajesC = new ArrayList<>();
                Boolean cumpleC = null;
                for (Parte p : partes) {
                    List<Renglon> r = ParteDAO.renglones(p.id());
                    todos.addAll(r);
                    if (c == Categoria.PORCINO) {
                        Comprobacion x = contratacion(p, ParteDAO.detalle(p.id(), c), r);
                        contratos.add(p.entidad() + " " + x.calculado());
                        mensajesC.addAll(x.mensajes());
                        cumpleC = (cumpleC == null || cumpleC) && x.cumple();
                    }
                }
                filas.add(suma(partes, todos, sufijo));
                Comprobacion b = rendimientos(todos);
                filas.add(new Comprobacion(b.regla(), b.nombre() + sufijo, b.esperado(), b.calculado(), b.cumple(), b.mensajes()));
                filas.add(new Comprobacion("V-C", "Contratación 100 % (RN-05)" + sufijo, cumpleC == null ? "—" : "100,00 %",
                        cumpleC == null ? "—" : String.join("; ", contratos), cumpleC, mensajesC));
                filas.add(verificados(c, desde, hasta, sufijo));
            }
            filas.add(matriz(param));
            filas.add(factores(param));
            return new Validacion(ambito, filas, null);
        } catch (SQLException e) {
            throw new ErrorSistema("E-1201", e);
        }
    }
    

    /** V-A consolidado: Σ de los renglones de cada parte = total por concepto que suma la base (2 decimales). */
    static Comprobacion suma(List<Parte> partes, List<Renglon> renglones, String sufijo) throws SQLException {
        Map<String, BigDecimal[]> sistema = new java.util.TreeMap<>();
        for (Renglon r : renglones) {
            BigDecimal[] t = sistema.computeIfAbsent(r.concepto(), k -> new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO});
            if (r.cantidad() != null) t[0] = t[0].add(r.cantidad());
            if (r.superficie() != null) t[1] = t[1].add(r.superficie());
        }
        Map<String, BigDecimal[]> base = InformeDAO.totales(partes.stream().map(Parte::id).toList());
        List<String> valores = new ArrayList<>(), mensajes = new ArrayList<>();
        for (Map.Entry<String, BigDecimal[]> e : sistema.entrySet()) {
            BigDecimal[] t = base.getOrDefault(e.getKey(), new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO});
            for (int i = 0; i < 2; i++) {
                BigDecimal a = e.getValue()[i].setScale(2, RoundingMode.HALF_UP), b = t[i].setScale(2, RoundingMode.HALF_UP);
                if (i == 1 && a.signum() == 0 && b.signum() == 0) continue;
                if (i == 0 && a.signum() == 0 && b.signum() == 0) continue;
                String concepto = Listas.nombreConcepto(e.getKey()) + (i == 0 ? "" : " (ha)");
                valores.add(concepto + " " + Formato.decimal(a, 2));
                if (a.compareTo(b) != 0) {
                    mensajes.add("V-A: " + Mensajes.texto("MSG-12-05", "suma", Formato.decimal(a, 2), "total",
                            Formato.decimal(b, 2), "concepto", concepto));
                }
            }
        }
        return new Comprobacion("V-A", "Consistencia algebraica (RN-14)" + sufijo, "Σ partes = total consolidado",
                valores.isEmpty() ? "—" : String.join("; ", valores), mensajes.isEmpty(), mensajes);
    }

    /** V-F consolidado: ningún parte del período y la categoría pendiente de verificar (MSG-12-11). */
    static Comprobacion verificados(Categoria c, int desde, int hasta, String sufijo) throws SQLException {
        int n = InformeDAO.pendientes(c, desde, hasta);
        return new Comprobacion("V-F", "Partes verificados" + sufijo, "0 sin verificar", n + " sin verificar", n == 0,
                n == 0 ? List.of() : List.of("V-F: " + Mensajes.texto("MSG-12-11", "categoría", c.nombre, "n", n)));
    }
}
