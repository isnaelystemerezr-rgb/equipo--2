package alimentoanimal.control;

import alimentoanimal.datos.Conexion;
import alimentoanimal.datos.DocumentoDAO;
import alimentoanimal.datos.InformeDAO;
import alimentoanimal.datos.ParametroDAO;
import alimentoanimal.documentos.InformeProvincial;
import alimentoanimal.entidad.Balance;
import alimentoanimal.entidad.Informe;
import alimentoanimal.entidad.ParametroNormativo;
import alimentoanimal.entidad.Parte;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * CUS-14 Elaborar informe provincial (asistente PNT-14-01 a PNT-14-06). Incluye CUS-12 (ámbito consolidado) y
 * CUS-13. Errores del sistema: E-1401 leer, E-1402 guardar borrador, E-1403 generar y cerrar.
 */
public class CtrlElaborarInforme {

    /** Rangos de palabras de PNT-14-04 y PNT-14-05 (constantes de la especificación). */
    public static final int[] JUSTIFICACION = {30, 500}, INTRODUCCION = {150, 600}, ANALISIS = {300, 1500},
            CONCLUSIONES = {150, 600}, OMISIONES = {20, 300};
    static final BigDecimal NORMA_MIN = BigDecimal.ONE, NORMA_MAX = new BigDecimal("200.00"),
            UGM_MAX = new BigDecimal("9999999.99");

    public static boolean tienePermiso(String opcion) {
        return Autorizacion.coordinador(opcion);
    }

    // ------------------------------------------------------------------ PNT-14-01

    public List<Informe> informes() throws ErrorSistema {
        try {
            return InformeDAO.informes();
        } catch (SQLException e) {
            throw new ErrorSistema("E-1401", e);
        }
    }

    /** Valor inicial de 1.02: parámetro ANIO_META. */
    public int anioMeta() {
        try {
            for (ParametroNormativo p : ParametroDAO.todos()) {
                if (p.clave().equals("ANIO_META")) return p.valor().intValue();
            }
        } catch (SQLException e) {
            System.err.println("No se pudo leer ANIO_META: " + e);
        }
        return 2030;
    }

    /** Paso 8: 2000 ≤ inicio ≤ año actual; inicio < meta ≤ 2100 (MSG-14-01). null si es válido. */
    public static String errorPeriodo(String inicio, String meta) {
        String a = Formato.texto(inicio), b = Formato.texto(meta);
        if (!a.matches("\\d{4}") || !b.matches("\\d{4}")) return Mensajes.texto("MSG-14-01");
        int x = Integer.parseInt(a), y = Integer.parseInt(b);
        if (x < 2000 || x > LocalDate.now().getYear() || y <= x || y > 2100) return Mensajes.texto("MSG-14-01");
        return null;
    }

    /** Pasos 9 a 11: informe cerrado del período (MSG-14-02), borrador existente (MSG-14-03) o nuevo. */
    public record Apertura(Borrador borrador, Informe cerrado, boolean existente) {}

    public Apertura nuevo(int inicio, int meta, String usuario) throws ErrorSistema {
        try {
            Informe borrador = null;
            for (Informe i : InformeDAO.informes()) {
                if (i.anioInicio() != inicio || i.anioMeta() != meta) continue;
                if (!i.editable()) return new Apertura(null, i, false);
                if (borrador == null) borrador = i;
            }
            if (borrador != null) return new Apertura(abrir(borrador), null, true);
            int id = Conexion.transaccion(usuario, con -> InformeDAO.insertar(con, inicio, meta, usuario));
            return new Apertura(abrir(InformeDAO.informe(id)), null, false);
        } catch (SQLException e) {
            throw new ErrorSistema("E-1401", e);
        }
    }

    /** Estado del asistente: lo que el Coordinador marca y escribe, y el último cálculo. */
    public static final class Borrador {
        public Informe informe;
        public final List<Parte> verificados;
        public final Set<Integer> incluidos = new LinkedHashSet<>();
        public final List<String> cobertura;
        public CtrlConvertirBalances.Resultado resultado;
        public BigDecimal normaVacuno, normaMenor, ugmVacuno, ugmMenor;
        public String justificacion, introduccion, analisis, conclusiones, omisiones;
        public LocalDate fecha;
        public boolean cambios;

        Borrador(Informe i, List<Parte> verificados, List<Integer> guardados, List<String> cobertura) {
            this.informe = i;
            this.verificados = verificados;
            this.cobertura = cobertura;
            if (guardados.isEmpty()) {
                verificados.forEach(p -> incluidos.add(p.id()));                         // por defecto todos
            } else {
                incluidos.addAll(guardados);
            }
            normaVacuno = i.normaVacuno();
            normaMenor = i.normaMenor();
            ugmVacuno = i.ugmVacuno();
            ugmMenor = i.ugmMenor();
            justificacion = i.justificacionMetas();
            introduccion = i.introduccion();
            analisis = i.analisis();
            conclusiones = i.conclusiones();
            omisiones = i.omisiones();
            fecha = i.fechaElaboracion() != null ? i.fechaElaboracion() : LocalDate.now();
        }

        public List<Parte> partesIncluidos() {
            return verificados.stream().filter(p -> incluidos.contains(p.id())).toList();
        }

        public int hasta() {
            return CtrlElaborarInforme.hasta(informe);
        }
    }

    /**
     * Último año del período base: los 5 años desde el año de inicio («Promedio 5 años ant.» de 3.03), sin pasar
     * del año actual ni llegar al año meta.
     */
    public static int hasta(Informe i) {
        return Math.min(i.anioInicio() + 4, Math.min(LocalDate.now().getYear(), i.anioMeta() - 1));
    }

    /** Pasos 12 a 18: partes «Verificado» del período, los ya incluidos y la cobertura faltante (2.02). */
    public Borrador abrir(Informe i) throws ErrorSistema {
        try {
            List<Parte> verificados = InformeDAO.verificados(i.anioInicio(), hasta(i));
            return new Borrador(i, verificados, InformeDAO.incluidos(i.id()), cobertura(verificados));
        } catch (SQLException e) {
            throw new ErrorSistema("E-1401", e);
        }
    }

    /** 2.02: «entidad – categoría» de las entidades activas sin parte verificado en una categoría que les corresponde. */
    static List<String> cobertura(List<Parte> verificados) throws SQLException {
        Set<String> con = new LinkedHashSet<>();
        for (Parte p : verificados) con.add(p.idEntidad() + "|" + p.categoria().codigo());
        List<String> faltan = new ArrayList<>();
        for (Object[] x : InformeDAO.categoriasPorEntidad()) {
            alimentoanimal.entidad.Categoria c = (alimentoanimal.entidad.Categoria) x[2];
            if (!con.contains(x[0] + "|" + c.codigo())) faltan.add(x[1] + " – " + c.nombre);
        }
        return faltan;
    }

    /** Número de entidades distintas en la cobertura faltante (MSG-14-05). */
    public static int entidadesFaltantes(Borrador b) {
        return (int) b.cobertura.stream().map(s -> s.substring(0, s.lastIndexOf(" – "))).distinct().count();
    }

    // ------------------------------------------------------------------ PNT-14-03 y PNT-14-04

    /** CUS-13 con los partes incluidos y las metas actuales. */
    public CtrlConvertirBalances.Resultado calcular(Borrador b) throws ErrorSistema {
        b.resultado = new CtrlConvertirBalances().calcular(b.partesIncluidos(),
                new CtrlConvertirBalances.Metas(b.normaVacuno, b.normaMenor, b.ugmVacuno, b.ugmMenor));
        if (b.normaVacuno == null) b.normaVacuno = b.resultado.metas().normaVacuno();
        if (b.normaMenor == null) b.normaMenor = b.resultado.metas().normaMenor();
        if (b.ugmVacuno == null) b.ugmVacuno = b.resultado.metas().ugmVacuno();
        if (b.ugmMenor == null) b.ugmMenor = b.resultado.metas().ugmMenor();
        return b.resultado;
    }

    /** Pasos 40-41: 4.01 y 4.02 (norma) o 4.03 (UGM) con coma decimal y 2 decimales. null si es válido. */
    public static String errorNumero(String texto, boolean norma) {
        String t = Formato.texto(texto);
        if (t.isEmpty()) return Mensajes.texto("MSG-14-08");
        if (!t.matches("\\d+(,\\d{1,2})?")) return Mensajes.texto("MSG-14-09", "n", 2);
        BigDecimal v = new BigDecimal(t.replace(',', '.'));
        BigDecimal min = norma ? NORMA_MIN : BigDecimal.ZERO, max = norma ? NORMA_MAX : UGM_MAX;
        if (v.compareTo(min) < 0 || v.compareTo(max) > 0) {
            return Mensajes.texto("MSG-14-10", "mín", Formato.miles(min, 2), "máx", Formato.miles(max, 2));
        }
        return null;
    }

    public static BigDecimal numero(String texto) {
        return new BigDecimal(Formato.texto(texto).replace(',', '.'));
    }

    /** MSG-14-11 de cada indicador cuya meta es menor que el promedio de partida. */
    public static List<String> metasMenores(CtrlConvertirBalances.Resultado r, int anioMeta) {
        List<String> m = new ArrayList<>();
        if (r == null) return m;
        for (Balance t : r.tablas()) {
            for (Balance.Indicador x : t.indicadores()) {
                if (x.meta().compareTo(x.base()) < 0) {
                    m.add(Mensajes.texto("MSG-14-11", "2030", anioMeta, "indicador", t.nombre() + " · " + x.nombre(),
                            "valor", Formato.miles(x.base(), 2)));
                }
            }
        }
        return m;
    }

    /** 4.04: por categoría (Tablas 1 a 4), la brecha meta − promedio en alimento (tn), hectáreas y valor (MM CUP). */
    public static List<String[]> brechas(CtrlConvertirBalances.Resultado r) {
        List<String[]> filas = new ArrayList<>();
        if (r == null) return filas;
        for (Balance t : r.tablas()) {
            if (t.numero() == 5 || !t.estado().equals(Balance.CALCULADA)) continue;
            BigDecimal tn = BigDecimal.ZERO, ha = BigDecimal.ZERO, valor = BigDecimal.ZERO;
            for (Balance.Indicador x : t.indicadores()) {
                boolean total = x.nombre().startsWith("Alimento total") || x.nombre().startsWith("Total");
                if (total) tn = tn.add(x.diferencia());
                if (x.columna().equals("superficie_ha")) ha = ha.add(x.diferencia());
                if (x.columna().equals("valor_cup")) valor = valor.add(x.diferencia());
            }
            filas.add(new String[] {t.nombre(), Formato.miles(tn, 2), Formato.miles(ha, 2),
                    Formato.miles(valor.divide(BigDecimal.valueOf(1_000_000), 2, RoundingMode.HALF_UP), 2)});
        }
        return filas;
    }

    // ------------------------------------------------------------------ PNT-14-05

    /** Palabras separadas por espacios. */
    public static int palabras(String texto) {
        String t = Formato.texto(texto);
        return t.isEmpty() ? 0 : t.split("\\s+").length;
    }

    /** MSG-14-15 / 14-13 / 14-14 de una sección; null si cumple o si es opcional y está vacía. */
    public static String errorSeccion(String seccion, String texto, int[] rango, boolean obligatoria) {
        int n = palabras(texto);
        if (n == 0) return obligatoria ? Mensajes.texto("MSG-14-15", "sección", seccion) : null;
        if (n < rango[0]) return Mensajes.texto("MSG-14-13", "sección", seccion, "n", n, "mín", rango[0]);
        if (n > rango[1]) return Mensajes.texto("MSG-14-14", "sección", seccion, "máx", rango[1], "n", n);
        return null;
    }

    /** 5.05: dd/mm/aaaa, no posterior a hoy (MSG-14-16). */
    public static LocalDate fecha(String texto) {
        String t = Formato.texto(texto);
        LocalDate f = t.matches("\\d{2}/\\d{2}/\\d{4}") ? Formato.fecha(t) : null;
        return f == null || f.isAfter(LocalDate.now()) ? null : f;
    }

    // ------------------------------------------------------------------ PNT-14-06

    /** 6.01: los 5 puntos de la lista de verificación. */
    public static boolean[] verificacion(Borrador b) {
        CtrlConvertirBalances.Resultado r = b.resultado;
        boolean metas = r != null && b.normaVacuno != null && b.normaMenor != null && b.ugmVacuno != null && b.ugmMenor != null
                && (metasMenores(r, b.informe.anioMeta()).isEmpty()
                || errorSeccion("Justificación", b.justificacion, JUSTIFICACION, true) == null);
        boolean secciones = errorSeccion("Introducción", b.introduccion, INTRODUCCION, true) == null
                && errorSeccion("Análisis", b.analisis, ANALISIS, true) == null
                && errorSeccion("Conclusiones", b.conclusiones, CONCLUSIONES, true) == null
                && errorSeccion("Omisiones", b.omisiones, OMISIONES, !b.cobertura.isEmpty()) == null;
        return new boolean[] {!b.incluidos.isEmpty(), r != null && r.completo(), metas, secciones,
                b.fecha != null && !b.fecha.isAfter(LocalDate.now())};
    }

    public static final String[] PUNTOS = {"Partes incluidos", "Tablas 1 a 5 calculadas", "Metas válidas",
            "Secciones completas", "Fecha de elaboración válida"};

    /** Pasos 30, 55 y 69: guarda el borrador (metas, textos, partes incluidos y tablas calculadas). */
    public void guardar(Borrador b, String usuario) throws ErrorSistema {
        try {
            Conexion.transaccion(usuario, con -> {
                InformeDAO.guardar(con, conDatos(b));
                InformeDAO.incluir(con, b.informe.id(), new ArrayList<>(b.incluidos));
                if (b.resultado != null) InformeDAO.guardarBalances(con, b.informe.id(), b.resultado.tablas());
                return null;
            });
            b.informe = InformeDAO.informe(b.informe.id());
            b.cambios = false;
        } catch (SQLException e) {
            throw new ErrorSistema("E-1402", e);
        }
    }

    private static Informe conDatos(Borrador b) {
        Informe i = b.informe;
        return new Informe(i.id(), i.numero(), i.anioInicio(), i.anioMeta(), b.normaVacuno, b.normaMenor, b.ugmVacuno,
                b.ugmMenor, b.justificacion, b.introduccion, b.analisis, b.conclusiones, b.omisiones, b.fecha, i.estado(),
                i.numeroOficial(), i.fechaOficial(), i.elaboradoPor());
    }

    /** Resultado de la generación: documentos, o el motivo por el que no se generó. */
    public record Generado(String numero, String nombreDocx, byte[] docx, String nombrePdf, byte[] pdf, String nombreXlsx,
                           byte[] xlsx, boolean cerradoPorOtro, String discrepancias) {}

    public static String nombreDocx(Informe i) {
        return "Informe_Provincial_" + i.anioInicio() + "-" + i.anioMeta() + ".docx";
    }

    public static String nombreXlsx(Informe i) {
        return "Tablas_" + i.anioInicio() + "-" + i.anioMeta() + ".xlsx";
    }

    /**
     * Pasos 62 a 67: reejecuta CUS-12 y CUS-13; con el informe bloqueado comprueba que sigue «Borrador» (CA-11),
     * guarda, lo cierra (IPP), genera DOC-14-01 (DOCX y PDF) y DOC-14-02 (XLSX) y los guarda.
     */
    public Generado generar(Borrador b, String usuario) throws ErrorSistema {
        CtrlValidarDatos.Validacion v = new CtrlValidarDatos().validarConsolidado(b.partesIncluidos(), b.informe.anioInicio(), b.hasta());
        if (v.parametro() != null || v.discrepancias() > 0) {
            String texto = v.parametro() != null ? v.parametro() : Mensajes.texto("MSG-12-02", "n", v.discrepancias())
                    + "\n" + String.join("\n", v.mensajes());
            return new Generado(null, null, null, null, null, null, null, false, texto);
        }
        calcular(b);
        if (!b.resultado.completo()) {
            return new Generado(null, null, null, null, null, null, null, false,
                    Mensajes.texto("MSG-14-17", "lista de pendientes: tablas sin calcular, secciones incompletas", PUNTOS[1]));
        }
        try {
            Generado g = Conexion.transaccion(usuario, con -> {
                if (!"Borrador".equals(InformeDAO.bloquear(con, b.informe.id()))) {
                    return new Generado(null, null, null, null, null, null, null, true, null);
                }
                InformeDAO.guardar(con, conDatos(b));
                InformeDAO.incluir(con, b.informe.id(), new ArrayList<>(b.incluidos));
                InformeDAO.guardarBalances(con, b.informe.id(), b.resultado.tablas());
                String numero = InformeDAO.cerrar(con, b.informe.id());
                Informe cerrado = InformeDAO.informe(con, b.informe.id());
                InformeProvincial doc = new InformeProvincial(cerrado, b.resultado, b.cobertura, brechas(b.resultado),
                        b.partesIncluidos().size());
                byte[] docx = doc.docx(), pdf = doc.pdf(), xlsx = doc.xlsx();
                String nDocx = nombreDocx(cerrado), nPdf = nDocx.replace(".docx", ".pdf"), nXlsx = nombreXlsx(cerrado);
                DocumentoDAO.insertarDe(con, "id_informe", "DOC-14-01", numero, cerrado.id(), nDocx, "DOCX", docx, usuario);
                DocumentoDAO.insertarDe(con, "id_informe", "DOC-14-01", numero, cerrado.id(), nPdf, "PDF", pdf, usuario);
                DocumentoDAO.insertarDe(con, "id_informe", "DOC-14-02", numero, cerrado.id(), nXlsx, "XLSX", xlsx, usuario);
                return new Generado(numero, nDocx, docx, nPdf, pdf, nXlsx, xlsx, false, null);
            });
            if (g.numero() != null) {
                b.informe = InformeDAO.informe(b.informe.id());
                b.cambios = false;
            }
            return g;
        } catch (SQLException e) {
            throw new ErrorSistema("E-1403", e);
        }
    }

    // ------------------------------------------------------------------ modo consulta

    /** Las tablas guardadas de un informe cerrado (consulta), en el orden de CUS-13. */
    public List<Balance> tablasGuardadas(Informe i) throws ErrorSistema {
        try {
            Map<Integer, Map<String, Object[]>> m = InformeDAO.balances(i.id());
            List<Balance> r = new ArrayList<>();
            for (int n = 1; n <= 5; n++) {
                List<Balance.Indicador> ind = new ArrayList<>();
                Map<String, Object[]> filas = m.get(n);
                if (filas != null) {
                    filas.forEach((nombre, x) -> ind.add(new Balance.Indicador(nombre, (String) x[0],
                            x[2] == null ? BigDecimal.ZERO : (BigDecimal) x[2], x[1] == null ? BigDecimal.ZERO : (BigDecimal) x[1],
                            (BigDecimal) x[3])));
                }
                r.add(new Balance(n, CtrlConvertirBalances.nombreTabla(n), ind.isEmpty() ? Balance.SIN_CALCULAR : Balance.CALCULADA,
                        null, ind));
            }
            return r;
        } catch (SQLException e) {
            throw new ErrorSistema("E-1401", e);
        }
    }

    /** Documento ya emitido: {nombre, contenido} o null. */
    public Object[] documento(String tipo, String numero, String formato) throws ErrorSistema {
        try {
            return DocumentoDAO.contenido(tipo, numero, formato);
        } catch (SQLException e) {
            throw new ErrorSistema("E-1401", e);
        }
    }
}
