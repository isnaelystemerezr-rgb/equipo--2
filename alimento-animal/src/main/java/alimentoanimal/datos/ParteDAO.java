package alimentoanimal.datos;

import alimentoanimal.entidad.Categoria;
import alimentoanimal.entidad.DetalleParte;
import alimentoanimal.entidad.Parte;
import alimentoanimal.entidad.ParteNuevo;
import alimentoanimal.entidad.Renglon;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tabla parte_primario con sus tablas de detalle (detalle_vacuno, detalle_menor, detalle_pienso,
 * detalle_laboral) y sus renglones (parte_renglon): registro (CUS-01), lectura y verificación (CUS-02),
 * conteos de una entidad (CUS-22, CUS-24) y recálculo de plazos (CUS-28).
 */
public final class ParteDAO {

    /** V-02: la misma función que usa la base al guardar (trg_fecha_limite_parte). */
    static final String SQL_FECHA_LIMITE = """
            SELECT fn_quinto_dia_habil(?)""";

    /** V-03: otro parte de la misma entidad, categoría y período, en cualquier estado. */
    static final String SQL_DUPLICADO = """
            SELECT numero_registro FROM parte_primario WHERE id_entidad = ? AND categoria = ? AND periodo = ?""";

    /** Número PAA, fecha límite, estado «Recibido» y entrada del historial los pone la base (triggers). */
    static final String SQL_INSERTAR = """
            INSERT INTO parte_primario (id_entidad, categoria, periodo, fecha_recepcion, medio_recepcion,
                                        numero_planilla, observaciones, registrado_por)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            RETURNING id_parte, numero_registro, fecha_limite_entrega, registrado_en""";

    static final String SQL_DETALLE_VACUNO = """
            INSERT INTO detalle_vacuno (id_parte, prod_pastos_tn, prod_forrajes_tn, prod_proteicas_tn,
                                        prod_concentrados_tn, cert_uso_suelo, numero_certificacion, fecha_emision_cert)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)""";

    static final String SQL_DETALLE_MENOR = """
            INSERT INTO detalle_menor (id_parte, ha_bancos_proteina, ha_bancos_forraje, tn_biomasa_forrajes,
                                       usa_bancos_locales, ha_bancos_locales_usadas, volumen_heno_ensilaje_tn)
            VALUES (?, ?, ?, ?, ?, ?, ?)""";

    static final String SQL_DETALLE_PIENSO = """
            INSERT INTO detalle_pienso (id_parte, ha_contratadas, numero_contrato, residuos_cosecha_tn,
                                        riego_certificado, compromiso_entrega, nombre_planta_pienso)
            VALUES (?, ?, ?, ?, ?, ?, ?)""";

    static final String SQL_DETALLE_LABORAL = """
            INSERT INTO detalle_laboral (id_parte, incremento_ha_agricolas, incremento_instalaciones,
                                         fundamentacion, graduados_universitarios, graduados_tecnicos)
            VALUES (?, ?, ?, ?, ?, ?)""";

    static final String SQL_RENGLON = """
            INSERT INTO parte_renglon (id_parte, concepto, cantidad, superficie_ha, rendimiento_tn_ha,
                                       produccion_tn, precio_cup, plazas_solicitadas, especialidades)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""";

    static final String SELECT_PARTE = """
            SELECT p.id_parte, p.numero_registro, e.id_entidad, e.codigo, e.nombre, e.tipo, p.categoria, p.periodo,
                   p.fecha_recepcion, p.medio_recepcion, p.numero_planilla, p.fecha_limite_entrega, p.estado,
                   p.observaciones, p.registrado_por, p.registrado_en,
                   (SELECT count(*) FROM adjunto a WHERE a.id_parte = p.id_parte) AS adjuntos
            FROM parte_primario p JOIN entidad_productiva e ON e.id_entidad = p.id_entidad""";

    /**
     * Paso 3 de CUS-02: partes «Recibido», más antiguos primero. No incluye los que otro especialista
     * tiene abiertos en PNT-02-02 (bloqueo consultivo de clase 2 = ReservaDAO.PARTE_EN_VERIFICACION).
     */
    static final String SQL_RECIBIDOS = SELECT_PARTE + """

            WHERE p.estado = 'Recibido'
              AND NOT EXISTS (SELECT 1 FROM pg_locks l
                              WHERE l.locktype = 'advisory' AND l.classid = 2 AND l.objid = p.id_parte AND l.objsubid = 2)
            ORDER BY p.fecha_recepcion, p.numero_registro""";

    static final String SQL_POR_ID = SELECT_PARTE + """

            WHERE p.id_parte = ?""";

    static final String SQL_VACUNO = """
            SELECT prod_pastos_tn, prod_forrajes_tn, prod_proteicas_tn, prod_concentrados_tn, cert_uso_suelo,
                   numero_certificacion, fecha_emision_cert
            FROM detalle_vacuno WHERE id_parte = ?""";

    static final String SQL_MENOR = """
            SELECT ha_bancos_proteina, ha_bancos_forraje, tn_biomasa_forrajes, usa_bancos_locales,
                   ha_bancos_locales_usadas, volumen_heno_ensilaje_tn
            FROM detalle_menor WHERE id_parte = ?""";

    static final String SQL_PIENSO = """
            SELECT ha_contratadas, numero_contrato, residuos_cosecha_tn, riego_certificado, compromiso_entrega,
                   nombre_planta_pienso
            FROM detalle_pienso WHERE id_parte = ?""";

    static final String SQL_LABORAL = """
            SELECT incremento_ha_agricolas, incremento_instalaciones, fundamentacion, graduados_universitarios,
                   graduados_tecnicos
            FROM detalle_laboral WHERE id_parte = ?""";

    static final String SQL_RENGLONES = """
            SELECT concepto, cantidad, superficie_ha, rendimiento_tn_ha, produccion_tn, precio_cup,
                   plazas_solicitadas, especialidades
            FROM parte_renglon WHERE id_parte = ?""";

    /**
     * Pasos 33-36 de CUS-02: los 4 puntos «Cumple», la observación, quién y cuándo; solo si el parte sigue
     * «Recibido» (VR-05). El número CAC lo asigna la base (trg_num_02_cac).
     */
    static final String SQL_VERIFICAR = """
            UPDATE parte_primario
            SET chk_identificacion = true, chk_documentos = true, chk_cifras = true, chk_certificaciones = true,
                observaciones_verificacion = ?, verificado_por = ?, verificado_en = now(), estado = 'Verificado'
            WHERE id_parte = ? AND estado = 'Recibido'
            RETURNING numero_constancia, verificado_en""";

    static final String SQL_CONTEO_POR_ESTADO = """
            SELECT estado, count(*) FROM parte_primario WHERE id_entidad = ? GROUP BY estado""";

    /** «En curso» = Recibido + Objetado + En inspección (VR-04 de CUS-22, VR-03 de CUS-24). */
    static final String SQL_EN_CURSO = """
            SELECT count(*) FROM parte_primario
            WHERE id_entidad = ? AND estado IN ('Recibido', 'Objetado', 'En inspeccion')""";

    /** Partes con plazo abierto: los que recalcula la base al cambiar el calendario (trg_recalcular_plazos). */
    static final String SQL_PLAZOS_ABIERTOS = """
            SELECT count(*) FROM parte_primario WHERE estado IN ('Recibido', 'Objetado')""";

    static final String SQL_RECALCULAR_PLAZOS = """
            UPDATE parte_primario SET fecha_limite_entrega = fn_quinto_dia_habil(periodo)
            WHERE estado IN ('Recibido', 'Objetado')""";

    private ParteDAO() {}

    /** Partes de la entidad por estado, con el estado tal como está en la base. */
    public static Map<String, Integer> conteoPorEstado(int idEntidad) throws SQLException {
        return Conexion.consultar(con -> {
            Map<String, Integer> m = new LinkedHashMap<>();
            try (PreparedStatement ps = con.prepareStatement(SQL_CONTEO_POR_ESTADO)) {
                ps.setInt(1, idEntidad);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        m.put(rs.getString(1), rs.getInt(2));
                    }
                }
            }
            return m;
        });
    }

    public static int enCurso(int idEntidad) throws SQLException {
        return Conexion.consultar(con -> {
            try (PreparedStatement ps = con.prepareStatement(SQL_EN_CURSO)) {
                ps.setInt(1, idEntidad);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getInt(1);
                }
            }
        });
    }

    public static int plazosAbiertos() throws SQLException {
        return Conexion.consultar(con -> {
            try (PreparedStatement ps = con.prepareStatement(SQL_PLAZOS_ABIERTOS);
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        });
    }

    /** Recalcula las fechas límite con el parámetro y el calendario vigentes; devuelve cuántos partes tocó. */
    public static int recalcularPlazos(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_RECALCULAR_PLAZOS)) {
            return ps.executeUpdate();
        }
    }

    // ------------------------------------------------------------------ CUS-01 Registrar parte

    /** Fecha límite de entrega de un período (V-02), calculada por la base con el calendario vigente. */
    public static LocalDate fechaLimite(YearMonth periodo) throws SQLException {
        return Conexion.consultar(con -> {
            try (PreparedStatement ps = con.prepareStatement(SQL_FECHA_LIMITE)) {
                Sql.fecha(ps, 1, periodo.atDay(1));
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getDate(1).toLocalDate();
                }
            }
        });
    }

    /** V-03: número del parte que ya existe para la entidad, categoría y período, o null. */
    public static String duplicado(int idEntidad, Categoria categoria, YearMonth periodo) throws SQLException {
        return Conexion.consultar(con -> duplicado(con, idEntidad, categoria, periodo));
    }

    public static String duplicado(Connection con, int idEntidad, Categoria categoria, YearMonth periodo)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_DUPLICADO)) {
            ps.setInt(1, idEntidad);
            ps.setString(2, categoria.codigo());
            Sql.fecha(ps, 3, periodo.atDay(1));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    /** Lo que la base asignó al guardar el parte. */
    public record Registro(int id, String numero, LocalDate fechaLimite, LocalDateTime registradoEn) {}

    /** Paso 58: guarda el parte, su detalle y sus renglones dentro de la transacción {@code con}. */
    public static Registro insertar(Connection con, String usuario, ParteNuevo p) throws SQLException {
        Registro r;
        try (PreparedStatement ps = con.prepareStatement(SQL_INSERTAR)) {
            ps.setInt(1, p.encabezado().entidad().id());
            ps.setString(2, p.encabezado().categoria().codigo());
            Sql.fecha(ps, 3, p.encabezado().periodo().atDay(1));
            Sql.fecha(ps, 4, p.encabezado().fechaRecepcion());
            ps.setString(5, p.encabezado().medio());
            Sql.texto(ps, 6, p.encabezado().numeroPlanilla());
            Sql.texto(ps, 7, p.observaciones());
            ps.setString(8, usuario);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                r = new Registro(rs.getInt(1), rs.getString(2), rs.getDate(3).toLocalDate(),
                        rs.getTimestamp(4).toLocalDateTime());
            }
        }
        insertarDetalle(con, r.id(), p.detalle());
        try (PreparedStatement ps = con.prepareStatement(SQL_RENGLON)) {
            for (Renglon x : p.renglones()) {
                ps.setInt(1, r.id());
                ps.setString(2, x.concepto());
                Sql.decimal(ps, 3, x.cantidad());
                Sql.decimal(ps, 4, x.superficie());
                Sql.decimal(ps, 5, x.rendimiento());
                Sql.decimal(ps, 6, x.produccion());
                Sql.decimal(ps, 7, x.precio());
                Sql.entero(ps, 8, x.plazas());
                Sql.texto(ps, 9, x.especialidades());
                ps.executeUpdate();
            }
        }
        return r;
    }

    private static void insertarDetalle(Connection con, int id, DetalleParte d) throws SQLException {
        if (d instanceof DetalleParte.Vacuno v) {
            try (PreparedStatement ps = con.prepareStatement(SQL_DETALLE_VACUNO)) {
                ps.setInt(1, id);
                Sql.decimal(ps, 2, v.prodPastos());
                Sql.decimal(ps, 3, v.prodForrajes());
                Sql.decimal(ps, 4, v.prodProteicas());
                Sql.decimal(ps, 5, v.prodConcentrados());
                ps.setBoolean(6, v.certUsoSuelo());
                Sql.texto(ps, 7, v.numeroCertificacion());
                Sql.fecha(ps, 8, v.fechaEmisionCert());
                ps.executeUpdate();
            }
        } else if (d instanceof DetalleParte.Menor m) {
            try (PreparedStatement ps = con.prepareStatement(SQL_DETALLE_MENOR)) {
                ps.setInt(1, id);
                Sql.decimal(ps, 2, m.haBancosProteina());
                Sql.decimal(ps, 3, m.haBancosForraje());
                Sql.decimal(ps, 4, m.tnBiomasa());
                ps.setBoolean(5, m.usaBancosLocales());
                Sql.decimal(ps, 6, m.haBancosLocalesUsadas());
                Sql.decimal(ps, 7, m.volumenHenoEnsilaje());
                ps.executeUpdate();
            }
        } else if (d instanceof DetalleParte.Pienso p) {
            try (PreparedStatement ps = con.prepareStatement(SQL_DETALLE_PIENSO)) {
                ps.setInt(1, id);
                Sql.decimal(ps, 2, p.haContratadas());
                Sql.texto(ps, 3, p.numeroContrato());
                Sql.decimal(ps, 4, p.residuosCosecha());
                Sql.logico(ps, 5, p.riegoCertificado());
                Sql.logico(ps, 6, p.compromisoEntrega());
                Sql.texto(ps, 7, p.nombrePlanta());
                ps.executeUpdate();
            }
        } else if (d instanceof DetalleParte.Laboral l) {
            try (PreparedStatement ps = con.prepareStatement(SQL_DETALLE_LABORAL)) {
                ps.setInt(1, id);
                Sql.decimal(ps, 2, l.incrementoHa());
                ps.setInt(3, l.incrementoInstalaciones());
                ps.setString(4, l.fundamentacion());
                ps.setInt(5, l.graduadosUniversitarios());
                ps.setInt(6, l.graduadosTecnicos());
                ps.executeUpdate();
            }
        }
    }

    // ------------------------------------------------------------------ CUS-02 Verificar parte

    static Parte leer(ResultSet rs) throws SQLException {
        return new Parte(rs.getInt("id_parte"), rs.getString("numero_registro"), rs.getInt("id_entidad"),
                rs.getString("codigo"), rs.getString("nombre"), rs.getString("tipo"),
                Categoria.deCodigo(rs.getString("categoria")), YearMonth.from(Sql.fecha(rs, "periodo")),
                Sql.fecha(rs, "fecha_recepcion"), rs.getString("medio_recepcion"), rs.getString("numero_planilla"),
                Sql.fecha(rs, "fecha_limite_entrega"), rs.getString("estado"), rs.getString("observaciones"),
                rs.getString("registrado_por"), Sql.fechaHora(rs, "registrado_en"), rs.getInt("adjuntos"));
    }

    /** Partes «Recibido» que nadie está verificando, por fecha de recepción. */
    public static List<Parte> recibidos() throws SQLException {
        return Conexion.consultar(con -> {
            List<Parte> lista = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(SQL_RECIBIDOS);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(leer(rs));
                }
            }
            return lista;
        });
    }

    public static Parte porId(int id) throws SQLException {
        return Conexion.consultar(con -> porId(con, id));
    }

    public static Parte porId(Connection con, int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_POR_ID)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? leer(rs) : null;
            }
        }
    }

    /** Datos propios de la categoría (paso 13, 3.02). */
    public static DetalleParte detalle(int id, Categoria c) throws SQLException {
        return Conexion.consultar(con -> detalle(con, id, c));
    }

    public static DetalleParte detalle(Connection con, int id, Categoria c) throws SQLException {
        String sql = switch (c) {
            case VACUNO -> SQL_VACUNO;
            case MENOR -> SQL_MENOR;
            case PORCINO, AVICOLA -> SQL_PIENSO;
            case LABORAL -> SQL_LABORAL;
        };
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return switch (c) {
                    case VACUNO -> new DetalleParte.Vacuno(rs.getBigDecimal(1), rs.getBigDecimal(2),
                            rs.getBigDecimal(3), rs.getBigDecimal(4), rs.getBoolean(5), rs.getString(6),
                            Sql.fecha(rs, "fecha_emision_cert"));
                    case MENOR -> new DetalleParte.Menor(rs.getBigDecimal(1), rs.getBigDecimal(2),
                            rs.getBigDecimal(3), rs.getBoolean(4), rs.getBigDecimal(5), rs.getBigDecimal(6));
                    case PORCINO, AVICOLA -> new DetalleParte.Pienso(rs.getBigDecimal(1), rs.getString(2),
                            rs.getBigDecimal(3), Sql.logico(rs, "riego_certificado"),
                            Sql.logico(rs, "compromiso_entrega"), rs.getString(6));
                    case LABORAL -> new DetalleParte.Laboral(rs.getBigDecimal(1), rs.getInt(2),
                            rs.getString(3), rs.getInt(4), rs.getInt(5));
                };
            }
        }
    }

    public static List<Renglon> renglones(int id) throws SQLException {
        return Conexion.consultar(con -> renglones(con, id));
    }

    public static List<Renglon> renglones(Connection con, int id) throws SQLException {
        List<Renglon> lista = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(SQL_RENGLONES)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Renglon(rs.getString(1), rs.getBigDecimal(2), rs.getBigDecimal(3),
                            rs.getBigDecimal(4), rs.getBigDecimal(5), rs.getBigDecimal(6),
                            Sql.entero(rs, "plazas_solicitadas"), rs.getString(8)));
                }
            }
        }
        return lista;
    }

    /** Número de la constancia y momento de la verificación. */
    public record Verificacion(String constancia, LocalDateTime en) {}

    /** Pasos 34-36: deja el parte «Verificado»; null si ya no estaba «Recibido» (otro usuario lo cambió). */
    public static Verificacion verificar(Connection con, int id, String usuario, String observaciones)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_VERIFICAR)) {
            Sql.texto(ps, 1, observaciones);
            ps.setString(2, usuario);
            ps.setInt(3, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new Verificacion(rs.getString(1), rs.getTimestamp(2).toLocalDateTime()) : null;
            }
        }
    }
}
