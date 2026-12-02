package alimentoanimal.control;

import alimentoanimal.app.Sesion;
import alimentoanimal.datos.AdjuntoDAO;
import alimentoanimal.datos.Conexion;
import alimentoanimal.datos.DocumentoDAO;
import alimentoanimal.datos.EntidadDAO;
import alimentoanimal.datos.ParametroDAO;
import alimentoanimal.datos.ParteDAO;
import alimentoanimal.documentos.ComprobanteRegistro;
import alimentoanimal.entidad.Adjunto;
import alimentoanimal.entidad.Categoria;
import alimentoanimal.entidad.Concepto;
import alimentoanimal.entidad.DetalleParte;
import alimentoanimal.entidad.Encabezado;
import alimentoanimal.entidad.EntidadProductiva;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.ParteNuevo;
import alimentoanimal.entidad.Renglon;
import alimentoanimal.entidad.Rol;
import alimentoanimal.entidad.TipoDocumento;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * CUS-01 Registrar parte primario. Valida el encabezado (V-01 a V-03), los datos de la categoría
 * (V-04, V-05), los adjuntos (V-06, V-07) y la coherencia (V-08), y registra todo en una transacción
 * con su comprobante (V-09, paso 58 a 60). Los errores del sistema llevan el código E-0101 (registrar)
 * o E-0102 (lecturas).
 */
public class CtrlRegistrarParte {

    /**
     * Parámetros del paso 3 (CUS-28) que usa la aplicación. DIAS_PLAZO_ENTREGA lo aplica la base al calcular
     * la fecha límite (fn_quinto_dia_habil), así que no se lee aquí.
     */
    public static final List<String> PARAMETROS = List.of("MESES_RETRO_PERIODO", "MAX_ADJUNTOS", "MAX_MB_ADJUNTO");

    /** Tolerancias y rangos de las advertencias W-01 a W-05 (V-08). */
    static final BigDecimal TOL_W01 = new BigDecimal("0.10");
    static final BigDecimal TOL_W04 = new BigDecimal("0.02");
    static final BigDecimal W02_MIN = new BigDecimal("0.5"), W02_MAX = new BigDecimal("150");
    static final BigDecimal W03_YUCA_MIN = new BigDecimal("5"), W03_YUCA_MAX = new BigDecimal("40");
    static final BigDecimal W03_BONIATO_MIN = new BigDecimal("5"), W03_BONIATO_MAX = new BigDecimal("30");
    static final BigDecimal W05_HA_POR_UNIV = new BigDecimal("150");

    private static final String PATRON_PLANILLA = "[A-Za-z0-9/-]{1,30}";
    private static final String PATRON_DOCUMENTO = "[A-Za-z0-9/-]{3,30}";

    private int mesesRetro = 12;
    private int maxAdjuntos = 5;
    private int maxMb = 10;

    // ------------------------------------------------------------------ acceso y datos iniciales

    /** Paso 2 (CA-17): solo el grupo Especialista; si no, se anota el intento y se muestra VEN-01-13. */
    public static boolean tienePermiso(String opcion) {
        return Autorizacion.tieneRol(Rol.ESPECIALISTA, opcion);
    }

    /** Paso 3: entidades activas ordenadas por nombre y parámetros. */
    public List<EntidadProductiva> iniciar() throws ErrorSistema {
        try {
            Map<String, BigDecimal> p = ParametroDAO.vigentes(PARAMETROS);
            mesesRetro = p.getOrDefault("MESES_RETRO_PERIODO", BigDecimal.valueOf(12)).intValue();
            maxAdjuntos = p.getOrDefault("MAX_ADJUNTOS", BigDecimal.valueOf(5)).intValue();
            maxMb = p.getOrDefault("MAX_MB_ADJUNTO", BigDecimal.TEN).intValue();
            List<EntidadProductiva> activas = new ArrayList<>();
            for (EntidadProductiva e : EntidadDAO.todas()) {
                if (e.activa()) {
                    activas.add(e);
                }
            }
            activas.sort(Comparator.comparing(e -> Formato.clave(e.nombre())));
            return activas;
        } catch (SQLException e) {
            throw error(2, e);
        }
    }

    public int maxAdjuntos() {
        return maxAdjuntos;
    }

    /** Pasos 5-7: entidades cuyo código o nombre contiene el texto (desde 3 caracteres, sin tildes ni mayúsculas). */
    public static List<EntidadProductiva> buscar(List<EntidadProductiva> activas, String texto) {
        String t = Formato.clave(texto);
        List<EntidadProductiva> r = new ArrayList<>();
        if (t.length() < 3) {
            return r;
        }
        for (EntidadProductiva e : activas) {
            if (Formato.clave(e.codigo()).contains(t) || Formato.clave(e.nombre()).contains(t)) {
                r.add(e);
            }
        }
        return r;
    }

    /** Texto de cada entidad en la lista 1.01: «código – nombre (tipo)». */
    public static String texto(EntidadProductiva e) {
        return e.codigo() + " – " + e.nombre() + " (" + e.tipo() + ")";
    }

    /** Paso 4: años que abarcan los últimos MESES_RETRO_PERIODO meses, del más reciente al más antiguo. */
    public List<Integer> anios(LocalDate hoy) {
        List<Integer> r = new ArrayList<>();
        for (int a = hoy.getYear(); a >= YearMonth.from(hoy).minusMonths(mesesRetro).getYear(); a--) {
            r.add(a);
        }
        return r;
    }

    /** Paso 9 (V-02): fecha límite de entrega del período, con el calendario de días no hábiles. */
    public LocalDate fechaLimite(YearMonth periodo) throws ErrorSistema {
        try {
            return ParteDAO.fechaLimite(periodo);
        } catch (SQLException e) {
            throw error(2, e);
        }
    }

    // ------------------------------------------------------------------ PNT-01-01

    /** Resultado de V-01: errores por campo o el encabezado listo. */
    public record EncabezadoValidado(Errores errores, Encabezado encabezado) {}

    /**
     * Paso 15 (V-01): revisa 1.01 a 1.06 y devuelve todos los errores. {@code fechaLimite} es la que se
     * calculó al elegir el período (paso 9).
     */
    public EncabezadoValidado validarEncabezado(EntidadProductiva entidad, Categoria categoria, Integer mes,
                                                Integer anio, String fechaRecepcion, String medio,
                                                String planilla, LocalDate fechaLimite, LocalDate hoy) {
        Errores e = new Errores();
        if (entidad == null) e.agregar("1.01", Mensajes.texto("MSG-01-01"));
        if (categoria == null) e.agregar("1.02", Mensajes.texto("MSG-01-02"));
        YearMonth periodo = mes == null || anio == null ? null : YearMonth.of(anio, mes);
        YearMonth actual = YearMonth.from(hoy);
        if (periodo == null || periodo.isAfter(actual) || periodo.isBefore(actual.minusMonths(mesesRetro))) {
            e.agregar("1.03", Mensajes.texto("MSG-01-03"));
            periodo = null;
        }
        LocalDate recepcion = Formato.fecha(fechaRecepcion);
        if (recepcion == null) {
            e.agregar("1.04", Mensajes.texto("MSG-01-14"));
        } else if (recepcion.isAfter(hoy)) {
            e.agregar("1.04", Mensajes.texto("MSG-01-15"));
        } else if (periodo != null && recepcion.isBefore(periodo.atDay(1))) {
            e.agregar("1.04", Mensajes.texto("MSG-01-04"));
        }
        if (medio == null || !Listas.MEDIOS_RECEPCION.contains(medio)) e.agregar("1.05", Mensajes.texto("MSG-01-05"));
        String numero = Formato.texto(planilla);
        if (!numero.isEmpty() && !numero.matches(PATRON_PLANILLA)) e.agregar("1.06", Mensajes.texto("MSG-01-06"));
        if (e.hay()) {
            return new EncabezadoValidado(e, null);
        }
        return new EncabezadoValidado(e, new Encabezado(entidad, categoria, periodo, recepcion, medio,
                numero.isEmpty() ? null : numero, fechaLimite));
    }

    /** Cómo puede seguir el registro: entidad aún activa y sin parte duplicado (pasos 16-17 y 52). */
    public enum Estado { LISTO, ENTIDAD_INACTIVA, DUPLICADO }

    public record Comprobacion(Estado estado, String numeroExistente) {}

    /** Pasos 16-17 y 52: la entidad sigue activa (CA-03) y no hay otro parte igual (V-03, CA-05). */
    public Comprobacion comprobar(Encabezado h) throws ErrorSistema {
        try {
            EntidadProductiva e = EntidadDAO.porId(h.entidad().id());
            if (e == null || !e.activa()) {
                return new Comprobacion(Estado.ENTIDAD_INACTIVA, null);
            }
            String n = ParteDAO.duplicado(h.entidad().id(), h.categoria(), h.periodo());
            return n == null ? new Comprobacion(Estado.LISTO, null) : new Comprobacion(Estado.DUPLICADO, n);
        } catch (SQLException e) {
            throw error(2, e);
        }
    }

    /** Datos de MSG-01-07 / VEN-01-02. */
    public static Object[] datosDuplicado(Encabezado h, String numero) {
        return new Object[] {"entidad", h.entidad().nombre(), "categoría", h.categoria().nombre,
                "mm/aaaa", String.format("%02d/%d", h.periodo().getMonthValue(), h.periodo().getYear()),
                "número", numero};
    }

    // ------------------------------------------------------------------ formularios PNT-01-02 a 06

    /** Identificadores de los campos comunes de cada formulario (adjuntos y observaciones). */
    public static String idAdjuntos(Categoria c) {
        return switch (c) {
            case VACUNO -> "2.10";
            case MENOR -> "3.08";
            case PORCINO -> "4.10";
            case AVICOLA -> "5.12";
            case LABORAL -> "6.09";
        };
    }

    public static String idObservaciones(Categoria c) {
        return switch (c) {
            case VACUNO -> "2.11";
            case MENOR -> "3.09";
            case PORCINO -> "4.11";
            case AVICOLA -> "5.13";
            case LABORAL -> "6.10";
        };
    }

    /** Ventana de las reglas de la categoría: VEN-01-03 (vacuno) a VEN-01-07 (laboral). */
    public static String venReglas(Categoria c) {
        return "VEN-01-0" + (c.ordinal() + 3);
    }

    /**
     * Resultado de pasar los datos de un formulario por V-04 y V-05. Si hay {@code errores} (V-04) no se
     * evalúan las reglas; si hay {@code reglas} incumplidas (V-05), no hay datos.
     */
    public record Formulario(Errores errores, List<String> reglas, DetalleParte detalle, List<Renglon> renglones,
                             String observaciones) {
        public boolean valido() {
            return !errores.hay() && reglas.isEmpty();
        }
    }

    /**
     * Pasos 49-50: V-04 y, si pasa, V-05. {@code campos} tiene el texto de cada campo por su identificador
     * (los de 6.01 a 6.03 como «6.01/UNIVERSITARIOS»); {@code tablas}, las filas de las tablas repetibles
     * con el código del concepto en la primera columna.
     */
    public Formulario validar(Categoria c, Map<String, String> campos, Map<String, List<String[]>> tablas) {
        Campos f = new Campos(new Errores());
        String obs = f.texto(idObservaciones(c), campos.get(idObservaciones(c)), 5, 500, false);
        List<String> reglas = new ArrayList<>();
        List<Renglon> renglones = new ArrayList<>();
        DetalleParte d = switch (c) {
            case VACUNO -> vacuno(f, campos, tablas, reglas, renglones);
            case MENOR -> menor(f, campos, tablas, reglas, renglones);
            case PORCINO -> porcino(f, campos, reglas, renglones);
            case AVICOLA -> avicola(f, campos, reglas, renglones);
            case LABORAL -> laboral(f, campos, reglas, renglones);
        };
        if (f.errores().hay()) {
            return new Formulario(f.errores(), List.of(), null, List.of(), null);
        }
        if (!reglas.isEmpty()) {
            return new Formulario(f.errores(), reglas, null, List.of(), null);
        }
        return new Formulario(f.errores(), reglas, d, renglones, obs);
    }

    private DetalleParte vacuno(Campos f, Map<String, String> v, Map<String, List<String[]>> t,
                                List<String> reglas, List<Renglon> renglones) {
        renglones.addAll(cabezas(f, "2.01", t.get("2.01"), Listas.CATEGORIAS_ANIMAL));
        renglones.addAll(cultivos(f, "2.02", t.get("2.02")));
        BigDecimal pastos = f.decimal("2.03", v.get("2.03"), 2, "0", "9999999.99", true);
        BigDecimal forrajes = f.decimal("2.04", v.get("2.04"), 2, "0", "9999999.99", true);
        BigDecimal proteicas = f.decimal("2.05", v.get("2.05"), 2, "0", "9999999.99", true);
        BigDecimal concentrados = f.decimal("2.06", v.get("2.06"), 2, "0", "9999999.99", true);
        Boolean cert = Campos.siNo(v.get("2.07"));
        if (cert == null) f.faltaObligatorio("2.07", "");
        String numero = null;
        LocalDate emision = null;
        if (Boolean.TRUE.equals(cert)) {
            numero = documento(f, "2.08", v.get("2.08"));
            emision = fechaCertificacion(f, "2.09", v.get("2.09"));
        }
        if (Boolean.FALSE.equals(cert)) reglas.add(Mensajes.texto("MSG-01-16"));                       // RN-02
        return f.errores().hay() || !reglas.isEmpty() ? null : new DetalleParte.Vacuno(pastos, forrajes, proteicas,
                concentrados, true, numero, emision);
    }

    private DetalleParte menor(Campos f, Map<String, String> v, Map<String, List<String[]>> t,
                               List<String> reglas, List<Renglon> renglones) {
        renglones.addAll(cabezas(f, "3.01", t.get("3.01"), Listas.ESPECIES_MENOR));
        BigDecimal proteina = f.decimal("3.02", v.get("3.02"), 2, "0", "99999.99", true);
        BigDecimal forraje = f.decimal("3.03", v.get("3.03"), 2, "0", "99999.99", true);
        BigDecimal biomasa = f.decimal("3.04", v.get("3.04"), 2, "0", "9999999.99", true);
        Boolean usa = Campos.siNo(v.get("3.05"));
        BigDecimal usada = null;
        if (Boolean.TRUE.equals(usa)) {
            usada = f.decimal("3.06", v.get("3.06"), 2, "0.01", "99999.99", false);
            if (usada != null && proteina != null && usada.compareTo(proteina) > 0) {                      // paso 31
                f.enRango("3.06", usada, new BigDecimal("0.01"), proteina, 2);
                usada = null;
            }
        }
        BigDecimal volumen = f.decimal("3.07", v.get("3.07"), 2, "0", "9999999.99", false);
        if (usa == null || (usa && usada == null)) reglas.add(Mensajes.texto("MSG-01-17"));           // RN-03
        if (volumen == null && Campos.vacio(v.get("3.07"))) reglas.add(Mensajes.texto("MSG-01-18"));  // RN-04
        return f.errores().hay() || !reglas.isEmpty() ? null
                : new DetalleParte.Menor(proteina, forraje, biomasa, usa, usada, volumen);
    }

    private DetalleParte porcino(Campos f, Map<String, String> v, List<String> reglas, List<Renglon> renglones) {
        BigDecimal yuca = f.decimal("4.01", v.get("4.01"), 2, "0", "99999.99", true);
        BigDecimal boniato = f.decimal("4.02", v.get("4.02"), 2, "0", "99999.99", true);
        if (yuca != null && boniato != null && yuca.add(boniato).signum() == 0) {
            f.errores().agregar("4.01", Mensajes.texto("MSG-01-13"));
        }
        renglones.add(siembra(f, Listas.YUCA, yuca, "4.03", v.get("4.03"), "100.00", null, null, "4.05", v.get("4.05")));
        renglones.add(siembra(f, Listas.BONIATO, boniato, "4.04", v.get("4.04"), "100.00", null, null, "4.06", v.get("4.06")));
        BigDecimal contratadas = f.decimal("4.07", v.get("4.07"), 2, "0", "99999.99", true);
        String contrato = contratadas != null && contratadas.signum() > 0 ? documento(f, "4.08", v.get("4.08")) : null;
        BigDecimal residuos = f.decimal("4.09", v.get("4.09"), 2, "0", "9999999.99", false);
        if (contratadas != null && yuca != null && boniato != null && contratadas.compareTo(yuca.add(boniato)) < 0) {
            reglas.add(Mensajes.texto("MSG-01-19", "x", Formato.decimal(contratadas, 2),
                    "y", Formato.decimal(yuca.add(boniato), 2)));                                          // RN-05
        }
        if (residuos == null && Campos.vacio(v.get("4.09"))) reglas.add(Mensajes.texto("MSG-01-20")); // RN-06
        return f.errores().hay() || !reglas.isEmpty() ? null
                : new DetalleParte.Pienso(contratadas, contrato, residuos, null, null, null);
    }

    private DetalleParte avicola(Campos f, Map<String, String> v, List<String> reglas, List<Renglon> renglones) {
        BigDecimal maiz = f.decimal("5.01", v.get("5.01"), 2, "0", "99999.99", true);
        BigDecimal soya = f.decimal("5.02", v.get("5.02"), 2, "0", "99999.99", true);
        if (maiz != null && soya != null && maiz.add(soya).signum() == 0) {
            f.errores().agregar("5.01", Mensajes.texto("MSG-01-13"));
        }
        renglones.add(siembra(f, Listas.MAIZ, maiz, "5.03", v.get("5.03"), "50.00", "5.05", v.get("5.05"), "5.07", v.get("5.07")));
        renglones.add(siembra(f, Listas.SOYA, soya, "5.04", v.get("5.04"), "50.00", "5.06", v.get("5.06"), "5.08", v.get("5.08")));
        Boolean riego = Campos.siNo(v.get("5.09"));
        Boolean compromiso = Campos.siNo(v.get("5.10"));
        String planta = Boolean.TRUE.equals(compromiso) ? f.texto("5.11", v.get("5.11"), 3, 80, true) : null;
        if (!Boolean.TRUE.equals(riego)) reglas.add(Mensajes.texto("MSG-01-21"));                      // RN-07
        if (!Boolean.TRUE.equals(compromiso)) reglas.add(Mensajes.texto("MSG-01-22"));                 // RN-08
        return f.errores().hay() || !reglas.isEmpty() ? null
                : new DetalleParte.Pienso(null, null, null, true, true, planta);
    }

    private DetalleParte laboral(Campos f, Map<String, String> v, List<String> reglas, List<Renglon> renglones) {
        boolean hayPlazas = false;
        for (Concepto nivel : Listas.NIVELES_LABORALES) {
            Integer base = f.entero("6.01", v.get("6.01/" + nivel.codigo()), 0, 99999, true);
            Integer plazas = f.entero("6.02", v.get("6.02/" + nivel.codigo()), 0, 99999, true);
            String especialidades = null;
            if (plazas != null && plazas > 0) {
                hayPlazas = true;
                especialidades = f.texto("6.03", v.get("6.03/" + nivel.codigo()), 3, 200, true);
            }
            if (base != null && plazas != null) {
                renglones.add(Renglon.nivel(nivel.codigo(), BigDecimal.valueOf(base), plazas, especialidades));
            }
        }
        if (!hayPlazas && !f.errores().tiene("6.02")) f.errores().agregar("6.02", Mensajes.texto("MSG-01-13"));
        BigDecimal incrementoHa = f.decimal("6.04", v.get("6.04"), 2, "0", "99999.99", true);
        Integer instalaciones = f.entero("6.05", v.get("6.05"), 0, 9999, true);
        String fundamentacion = f.texto("6.06", v.get("6.06"), 50, 1000, true);
        Integer univ = f.entero("6.07", v.get("6.07"), 0, 99999, false);
        Integer tec = f.entero("6.08", v.get("6.08"), 0, 99999, false);
        if (incrementoHa != null && instalaciones != null && incrementoHa.signum() == 0 && instalaciones == 0) {
            reglas.add(Mensajes.texto("MSG-01-23"));                                                     // RN-09
        }
        if ((univ == null && Campos.vacio(v.get("6.07"))) || (tec == null && Campos.vacio(v.get("6.08")))) {
            reglas.add(Mensajes.texto("MSG-01-24"));                                                     // RN-10
        }
        return f.errores().hay() || !reglas.isEmpty() ? null
                : new DetalleParte.Laboral(incrementoHa, instalaciones, fundamentacion, univ, tec);
    }

    /** Tablas 2.01 y 3.01: categoría o especie y cabezas; al menos una fila con cabezas > 0. */
    private List<Renglon> cabezas(Campos f, String id, List<String[]> filas, List<Concepto> lista) {
        List<Renglon> r = new ArrayList<>();
        Set<String> usados = new HashSet<>();
        boolean algunaMayor = false;
        for (String[] fila : filas == null ? List.<String[]>of() : filas) {
            String concepto = fila[0];
            if (Campos.vacio(concepto) && Campos.vacio(fila[1])) continue;               // fila vacía: se ignora
            if (Campos.vacio(concepto)) {
                f.faltaObligatorio(id, "");
                continue;
            }
            if (!usados.add(concepto)) {
                f.errores().agregar(id, Mensajes.texto("MSG-01-12", "valor", Listas.nombreConcepto(concepto)));
                continue;
            }
            Integer n = f.entero(id, fila[1], 0, 999999, true);
            if (n != null) {
                algunaMayor |= n > 0;
                r.add(Renglon.cabezas(concepto, BigDecimal.valueOf(n)));
            }
        }
        if (!algunaMayor) f.errores().agregar(id, Mensajes.texto("MSG-01-13"));
        return r;
    }

    /** Tabla 2.02: cultivo, superficie y rendimiento; al menos una fila completa. */
    private List<Renglon> cultivos(Campos f, String id, List<String[]> filas) {
        List<Renglon> r = new ArrayList<>();
        Set<String> usados = new HashSet<>();
        for (String[] fila : filas == null ? List.<String[]>of() : filas) {
            if (Campos.vacio(fila[0]) && Campos.vacio(fila[1]) && Campos.vacio(fila[2])) continue;
            if (Campos.vacio(fila[0]) || Campos.vacio(fila[1]) || Campos.vacio(fila[2])) {
                f.faltaObligatorio(id, "");
                continue;
            }
            if (!usados.add(fila[0])) {
                f.errores().agregar(id, Mensajes.texto("MSG-01-12", "valor", Listas.nombreConcepto(fila[0])));
                continue;
            }
            BigDecimal sup = f.decimal(id, fila[1], 2, "0.01", "99999.99", true);
            BigDecimal rend = f.decimal(id, fila[2], 2, "0.01", "500.00", true);
            if (sup != null && rend != null) {
                r.add(Renglon.cultivo(fila[0], sup, rend, null, null));
            }
        }
        if (r.isEmpty()) f.faltaObligatorio(id, "");
        return r;
    }

    /**
     * Un cultivo de siembras para pienso: si sus hectáreas son 0, rendimiento, producción y precio no se
     * piden (pasos 35 y 38) y el renglón se guarda con la superficie 0.
     */
    private Renglon siembra(Campos f, Concepto cultivo, BigDecimal ha, String idRend, String rend, String maxRend,
                            String idProd, String prod, String idPrecio, String precio) {
        if (ha == null || ha.signum() == 0) {
            return Renglon.cultivo(cultivo.codigo(), ha == null ? BigDecimal.ZERO : ha, null, null, null);
        }
        BigDecimal r = f.decimal(idRend, rend, 2, "0.01", maxRend, true);
        BigDecimal p = idProd == null ? null : f.decimal(idProd, prod, 2, "0", "9999999.99", true);
        BigDecimal c = f.decimal(idPrecio, precio, 2, "0.01", "1000000.00", true);
        return Renglon.cultivo(cultivo.codigo(), ha, r, p, c);
    }

    /** N.º de certificación o de contrato: 3 a 30 letras, números, guion o barra (MSG-01-37). */
    private static String documento(Campos f, String id, String valor) {
        String t = Formato.texto(valor);
        if (!t.matches(PATRON_DOCUMENTO)) {
            f.errores().agregar(id, Mensajes.texto("MSG-01-37"));
            return null;
        }
        return t;
    }

    /** 2.09: fecha de emisión dd/mm/aaaa, no posterior a hoy (MSG-01-37, 14, 15). */
    private static LocalDate fechaCertificacion(Campos f, String id, String valor) {
        if (Campos.vacio(valor)) {
            f.errores().agregar(id, Mensajes.texto("MSG-01-37"));
            return null;
        }
        LocalDate d = Formato.fecha(valor);
        if (d == null) {
            f.errores().agregar(id, Mensajes.texto("MSG-01-14"));
            return null;
        }
        if (d.isAfter(LocalDate.now())) {
            f.errores().agregar(id, Mensajes.texto("MSG-01-15"));
            return null;
        }
        return d;
    }

    // ------------------------------------------------------------------ adjuntos (V-06, V-07)

    /** Paso 43 (V-07): el archivo que se quiere agregar, o el texto del error para VEN-01-08. */
    public ReglasArchivo.Revisado revisarArchivo(List<Adjunto> actuales, TipoDocumento tipo, String nombre, byte[] contenido) {
        return ReglasArchivo.revisar(actuales, tipo, nombre, contenido, maxAdjuntos, maxMb, "MSG-01-25", "MSG-01-27");
    }

    /** Paso 51 (V-06): el primer tipo obligatorio que falta, como texto de MSG-01-26, o null. */
    public static String documentoFaltante(Categoria c, DetalleParte d, List<Adjunto> adjuntos) {
        List<TipoDocumento> exigidos = new ArrayList<>(List.of(TipoDocumento.PLANILLA));
        switch (c) {
            case VACUNO -> exigidos.add(TipoDocumento.CERT_USO_SUELO);
            case MENOR -> {
                if (((DetalleParte.Menor) d).volumenHenoEnsilaje().signum() > 0) exigidos.add(TipoDocumento.CERT_RESERVA_SECA);
            }
            case PORCINO -> {
                if (((DetalleParte.Pienso) d).haContratadas().signum() > 0) exigidos.add(TipoDocumento.CONTRATO_PORCINO);
            }
            case AVICOLA -> exigidos.add(TipoDocumento.CERT_RIEGO);
            case LABORAL -> exigidos.add(TipoDocumento.FUNDAMENTACION);
        }
        for (TipoDocumento t : exigidos) {
            if (adjuntos.stream().noneMatch(a -> a.tipo() == t)) {
                return Mensajes.texto("MSG-01-26", "tipo de documento", t.nombre);
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ coherencia (V-08)

    /** Paso 53: advertencias W-01 a W-05 (no bloquean). Lista vacía si no hay diferencias. */
    public static List<String> advertencias(Categoria c, DetalleParte d, List<Renglon> renglones) {
        List<String> w = new ArrayList<>();
        switch (c) {
            case VACUNO -> {
                DetalleParte.Vacuno v = (DetalleParte.Vacuno) d;
                BigDecimal declarada = v.prodPastos().add(v.prodForrajes()).add(v.prodProteicas()).add(v.prodConcentrados());
                BigDecimal calculada = BigDecimal.ZERO;
                for (Renglon r : renglones) {
                    if (r.superficie() != null) calculada = calculada.add(r.superficie().multiply(r.rendimiento()));
                }
                if (calculada.signum() > 0) {
                    BigDecimal dif = declarada.subtract(calculada).abs().divide(calculada, 4, RoundingMode.HALF_UP);
                    if (dif.compareTo(TOL_W01) > 0) {
                        w.add("W-01: la producción declarada (" + ResumenParte.dec(declarada) + " tn) difiere en "
                                + pct(dif) + " de superficie × rendimiento (" + ResumenParte.dec(calculada) + " tn); tolerancia 10 %");
                    }
                }
            }
            case MENOR -> {
                DetalleParte.Menor m = (DetalleParte.Menor) d;
                BigDecimal ha = m.haBancosProteina().add(m.haBancosForraje());
                if (ha.signum() > 0) {
                    BigDecimal tnHa = m.tnBiomasa().divide(ha, 2, RoundingMode.HALF_UP);
                    if (tnHa.compareTo(W02_MIN) < 0 || tnHa.compareTo(W02_MAX) > 0) {
                        w.add("W-02: la biomasa producida equivale a " + ResumenParte.dec(tnHa)
                                + " tn por hectárea de bancos, fuera del rango de 0,50 a 150,00 tn/ha");
                    }
                } else if (m.tnBiomasa().signum() > 0) {
                    w.add("W-02: se declaran " + ResumenParte.dec(m.tnBiomasa()) + " tn de biomasa sin hectáreas de bancos");
                }
            }
            case PORCINO -> {
                rendimientoFuera(w, ResumenParte.buscar(renglones, "YUCA"), "yuca", W03_YUCA_MIN, W03_YUCA_MAX);
                rendimientoFuera(w, ResumenParte.buscar(renglones, "BONIATO"), "boniato", W03_BONIATO_MIN, W03_BONIATO_MAX);
            }
            case AVICOLA -> {
                produccionFuera(w, ResumenParte.buscar(renglones, "MAIZ"), "maíz");
                produccionFuera(w, ResumenParte.buscar(renglones, "SOYA"), "soya");
            }
            case LABORAL -> {
                DetalleParte.Laboral l = (DetalleParte.Laboral) d;
                Renglon univ = ResumenParte.buscar(renglones, "UNIVERSITARIOS");
                int maximo = l.incrementoHa().divide(W05_HA_POR_UNIV, 0, RoundingMode.CEILING).intValue();
                if (univ != null && univ.plazas() > maximo) {
                    w.add("W-05: se solicitan " + univ.plazas() + " plazas de universitarios y el incremento de "
                            + ResumenParte.dec(l.incrementoHa()) + " ha justifica " + maximo + " (una cada 150 ha)");
                }
            }
        }
        return w;
    }

    private static void rendimientoFuera(List<String> w, Renglon r, String cultivo, BigDecimal min, BigDecimal max) {
        if (r != null && r.rendimiento() != null
                && (r.rendimiento().compareTo(min) < 0 || r.rendimiento().compareTo(max) > 0)) {
            w.add("W-03: el rendimiento de " + cultivo + " (" + ResumenParte.dec(r.rendimiento())
                    + " tn/ha) está fuera del rango de " + ResumenParte.dec(min) + " a " + ResumenParte.dec(max) + " tn/ha");
        }
    }

    private static void produccionFuera(List<String> w, Renglon r, String cultivo) {
        if (r == null || r.rendimiento() == null) return;
        BigDecimal calculada = r.superficie().multiply(r.rendimiento());
        if (r.produccion().subtract(calculada).abs().compareTo(calculada.multiply(TOL_W04)) > 0) {
            w.add("W-04: la producción de " + cultivo + " (" + ResumenParte.dec(r.produccion())
                    + " tn) difiere más de 2 % de hectáreas × rendimiento (" + ResumenParte.dec(calculada) + " tn)");
        }
    }

    private static String pct(BigDecimal fraccion) {
        return Formato.decimal(fraccion.multiply(BigDecimal.valueOf(100)), 1) + " %";
    }

    // ------------------------------------------------------------------ registro (pasos 57 a 61)

    /** Resultado del registro: el parte quedó guardado, o se detectó CA-03 o CA-05 al guardar. */
    public record Registrado(Estado estado, String numero, boolean fueraDePlazo, byte[] comprobante,
                             String nombreComprobante, String numeroExistente) {}

    /**
     * Pasos 58-60 en una sola transacción: comprueba de nuevo la entidad y el duplicado, guarda el parte
     * (la base pone número, fecha límite, estado e historial con las advertencias aceptadas), sus adjuntos
     * y su comprobante DOC-01-01. Si algo falla no queda nada guardado ni se consume el número (CA-15).
     */
    public Registrado registrar(ParteNuevo p, List<String> advertencias) throws ErrorSistema {
        Encabezado h = p.encabezado();
        String usuario = Sesion.usuario();
        try {
            return Conexion.transaccion(usuario, con -> {
                EntidadProductiva e = EntidadDAO.porId(con, h.entidad().id());
                if (e == null || !e.activa()) {
                    return new Registrado(Estado.ENTIDAD_INACTIVA, null, false, null, null, null);
                }
                String existente = ParteDAO.duplicado(con, h.entidad().id(), h.categoria(), h.periodo());
                if (existente != null) {
                    return new Registrado(Estado.DUPLICADO, null, false, null, null, existente);
                }
                Conexion.fijar(con, "app.advertencias", String.join("; ", advertencias));
                ParteDAO.Registro r = ParteDAO.insertar(con, usuario, p);
                List<Adjunto> guardados = new ArrayList<>();
                for (Adjunto a : p.adjuntos()) {
                    guardados.add(AdjuntoDAO.insertar(con, r.id(), a, usuario));
                }
                byte[] pdf = ComprobanteRegistro.generar(r.numero(), h, r.fechaLimite(),
                        ResumenParte.filas(h.categoria(), p.detalle(), p.renglones()), guardados, advertencias,
                        Sesion.nombre() + " (" + usuario + ")", r.registradoEn());
                String archivo = ComprobanteRegistro.nombreArchivo(r.numero());
                DocumentoDAO.insertarDeParte(con, "DOC-01-01", r.numero(), r.id(), archivo, "PDF", pdf, usuario);
                return new Registrado(Estado.LISTO, r.numero(), h.fechaRecepcion().isAfter(r.fechaLimite()), pdf,
                        archivo, null);
            });
        } catch (SQLException ex) {
            if ("23505".equals(ex.getSQLState())) {              // otro usuario registró el mismo parte a la vez
                try {
                    String n = ParteDAO.duplicado(h.entidad().id(), h.categoria(), h.periodo());
                    if (n != null) return new Registrado(Estado.DUPLICADO, null, false, null, null, n);
                } catch (SQLException ignorada) {
                    // se informa el error original
                }
            }
            throw error(1, ex);
        }
    }

    static ErrorSistema error(int operacion, SQLException e) {
        return new ErrorSistema(String.format("E-01%02d", operacion), e);
    }
}
