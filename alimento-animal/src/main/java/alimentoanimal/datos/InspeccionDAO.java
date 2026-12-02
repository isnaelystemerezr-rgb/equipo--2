package alimentoanimal.datos;

import alimentoanimal.entidad.Categoria;
import alimentoanimal.entidad.OrdenInspeccion;
import alimentoanimal.entidad.Parcela;
import alimentoanimal.entidad.Superficies;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tablas orden_inspeccion y parcela_inspeccion: programar, reprogramar y anular la inspección (CUS-09),
 * cerrar el acta (CUS-10) y ajustar el parte según el acta (CUS-11). Los números IOI, AIC y CNF los pone la base.
 * También lee y ajusta las superficies del parte que se inspeccionan (decisión acordada: las de cada categoría).
 */
public final class InspeccionDAO {

    /** Orden con su parte, la orden a la que reemplaza y, si existe, el acta. */
    private static final String SELECT_ORDEN = ParteDAO.SELECT_PARTE.replace("FROM parte_primario p", """
                   , o.id_orden, o.numero_orden, o.motivo, o.justificacion, o.fecha_programada, o.lugar,
                   o.representante_entidad, o.estado AS estado_orden, o.programada_en, o.programada_por, o.motivo_cambio,
                   x.numero_orden AS numero_origen, o.numero_acta, o.fecha_inspeccion, o.resultado_acta,
                   o.representante_nombre, o.representante_cargo, o.firma, o.constancia_negativa,
                   o.numero_constancia_negativa, o.estado_acta, o.registrada_por, o.registrada_en
            FROM parte_primario p""") + """

            JOIN orden_inspeccion o ON o.id_parte = p.id_parte
            LEFT JOIN orden_inspeccion x ON x.id_orden = o.id_orden_origen""";

    /** PNT-09-02: todas las órdenes por fecha programada (el filtro por estado se aplica en pantalla). */
    static final String SQL_ORDENES = SELECT_ORDEN + """

            ORDER BY o.fecha_programada, o.id_orden""";

    /** PNT-10-01: órdenes «Programada» con el parte «En inspeccion», por fecha de la orden. */
    static final String SQL_PENDIENTES_ACTA = SELECT_ORDEN + """

            WHERE o.estado = 'Programada' AND p.estado = 'En inspeccion'
            ORDER BY o.programada_en, o.id_orden""";

    /** PNT-11-01: actas «Pendiente de ajuste» con el parte «En inspeccion», por fecha del acta. */
    static final String SQL_PENDIENTES_AJUSTE = SELECT_ORDEN + """

            WHERE o.estado_acta = 'Pendiente de ajuste' AND p.estado = 'En inspeccion'
            ORDER BY o.fecha_inspeccion, o.id_orden""";

    static final String SQL_DE_ORDEN = SELECT_ORDEN + """

            WHERE o.id_orden = ?""";

    /** VR-07 de CUS-09: la orden «Programada» del parte, si tiene una. */
    static final String SQL_ACTIVA = """
            SELECT numero_orden FROM orden_inspeccion WHERE id_parte = ? AND estado = 'Programada'""";

    static final String SQL_PARCELAS = """
            SELECT id_parcela, nombre_parcela, cultivo, superficie_declarada_ha, superficie_medida_ha, metodo_medicion,
                   observacion
            FROM parcela_inspeccion WHERE id_orden = ? ORDER BY id_parcela""";

    static final String SQL_INSERTAR = """
            INSERT INTO orden_inspeccion (id_parte, motivo, justificacion, fecha_programada, lugar, representante_entidad,
                                          id_orden_origen, motivo_cambio, programada_por)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            RETURNING id_orden, numero_orden, programada_en""";

    static final String SQL_PARCELA = """
            INSERT INTO parcela_inspeccion (id_orden, nombre_parcela, cultivo, superficie_declarada_ha)
            VALUES (?, ?, ?, ?)""";

    /** Estados de la orden, del acta y del parte, con las filas bloqueadas hasta el final de la transacción. */
    static final String SQL_BLOQUEAR = """
            SELECT o.estado, o.estado_acta, p.estado
            FROM orden_inspeccion o JOIN parte_primario p ON p.id_parte = o.id_parte
            WHERE o.id_orden = ?
            FOR UPDATE OF o, p""";

    static final String SQL_ESTADO_ORDEN = """
            UPDATE orden_inspeccion SET estado = ? WHERE id_orden = ?""";

    static final String SQL_MEDIR = """
            UPDATE parcela_inspeccion SET superficie_medida_ha = ?, metodo_medicion = ?, observacion = ?
            WHERE id_parcela = ? AND id_orden = ?""";

    /** CUS-10: el número AIC (y el CNF si se negó a firmar) los asignan los triggers al poner la fecha. */
    static final String SQL_CERRAR_ACTA = """
            UPDATE orden_inspeccion
            SET fecha_inspeccion = ?, resultado_acta = ?, declaracion_firmada = true, representante_nombre = ?,
                representante_cargo = ?, firma = ?, constancia_negativa = ?, estado_acta = 'Pendiente de ajuste',
                estado = 'Realizada', registrada_por = ?, registrada_en = now()
            WHERE id_orden = ?
            RETURNING numero_acta, numero_constancia_negativa, registrada_en""";

    static final String SQL_AJUSTADA = """
            UPDATE orden_inspeccion SET estado_acta = 'Ajustada', justificacion_ajuste = ?, ajustada_por = ?,
                                        ajustada_en = now()
            WHERE id_orden = ?""";

    // Superficies del parte (decisión acordada: las de cada categoría)
    static final String SQL_SUP_RENGLONES = """
            SELECT concepto, superficie_ha FROM parte_renglon WHERE id_parte = ? AND superficie_ha IS NOT NULL""";

    static final String SQL_SUP_MENOR = """
            SELECT ha_bancos_proteina, ha_bancos_forraje, CASE WHEN usa_bancos_locales THEN ha_bancos_locales_usadas END
            FROM detalle_menor WHERE id_parte = ?""";

    static final String SQL_SUP_LABORAL = """
            SELECT incremento_ha_agricolas, incremento_instalaciones FROM detalle_laboral WHERE id_parte = ?""";

    /** CUS-11 VR-03: la superficie declarada original se conserva la primera vez que se ajusta. */
    static final String SQL_AJUSTAR_RENGLON = """
            UPDATE parte_renglon SET superficie_original_ha = COALESCE(superficie_original_ha, superficie_ha),
                                     superficie_ha = ?
            WHERE id_parte = ? AND concepto = ?""";

    /** Cultivo medido que el parte no declaraba: se agrega con superficie original 0. */
    static final String SQL_NUEVO_RENGLON = """
            INSERT INTO parte_renglon (id_parte, concepto, superficie_ha, superficie_original_ha) VALUES (?, ?, ?, 0)""";

    static final String SQL_AJUSTAR_PROTEINA = """
            UPDATE detalle_menor SET ha_bancos_proteina = ? WHERE id_parte = ?""";

    static final String SQL_AJUSTAR_FORRAJE = """
            UPDATE detalle_menor SET ha_bancos_forraje = ? WHERE id_parte = ?""";

    static final String SQL_AJUSTAR_LABORAL = """
            UPDATE detalle_laboral SET incremento_ha_agricolas = ? WHERE id_parte = ?""";

    static final String SQL_DE_OFICIO = """
            UPDATE parte_primario SET ajustado_de_oficio = true WHERE id_parte = ?""";

    private InspeccionDAO() {}

    // ------------------------------------------------------------------ lecturas

    private static OrdenInspeccion leer(ResultSet rs) throws SQLException {
        OrdenInspeccion.Acta acta = rs.getString("numero_acta") == null ? null : new OrdenInspeccion.Acta(
                rs.getString("numero_acta"), Sql.fecha(rs, "fecha_inspeccion"), rs.getString("resultado_acta"),
                rs.getString("representante_nombre"), rs.getString("representante_cargo"), rs.getString("firma"),
                rs.getString("constancia_negativa"), rs.getString("numero_constancia_negativa"),
                rs.getString("estado_acta"), rs.getString("registrada_por"), Sql.fechaHora(rs, "registrada_en"));
        return new OrdenInspeccion(rs.getInt("id_orden"), rs.getString("numero_orden"), ParteDAO.leer(rs),
                rs.getString("motivo"), rs.getString("justificacion"), Sql.fecha(rs, "fecha_programada"),
                rs.getString("lugar"), rs.getString("representante_entidad"), rs.getString("estado_orden"),
                Sql.fechaHora(rs, "programada_en"), rs.getString("programada_por"), rs.getString("numero_origen"),
                rs.getString("motivo_cambio"), acta);
    }

    private static List<OrdenInspeccion> lista(String sql) throws SQLException {
        return Conexion.consultar(con -> {
            List<OrdenInspeccion> r = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) r.add(leer(rs));
            }
            return r;
        });
    }

    public static List<OrdenInspeccion> ordenes() throws SQLException {
        return lista(SQL_ORDENES);
    }

    public static List<OrdenInspeccion> pendientesDeActa() throws SQLException {
        return lista(SQL_PENDIENTES_ACTA);
    }

    public static List<OrdenInspeccion> pendientesDeAjuste() throws SQLException {
        return lista(SQL_PENDIENTES_AJUSTE);
    }

    public static OrdenInspeccion deOrden(int idOrden) throws SQLException {
        return Conexion.consultar(con -> deOrden(con, idOrden));
    }

    public static OrdenInspeccion deOrden(Connection con, int idOrden) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_DE_ORDEN)) {
            ps.setInt(1, idOrden);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? leer(rs) : null;
            }
        }
    }

    /** N.º de la orden «Programada» del parte, o null si no tiene. */
    public static String activa(int idParte) throws SQLException {
        return Conexion.consultar(con -> activa(con, idParte));
    }

    public static String activa(Connection con, int idParte) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_ACTIVA)) {
            ps.setInt(1, idParte);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    public static List<Parcela> parcelas(int idOrden) throws SQLException {
        return Conexion.consultar(con -> parcelas(con, idOrden));
    }

    public static List<Parcela> parcelas(Connection con, int idOrden) throws SQLException {
        List<Parcela> r = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(SQL_PARCELAS)) {
            ps.setInt(1, idOrden);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    r.add(new Parcela(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getBigDecimal(4),
                            rs.getBigDecimal(5), rs.getString(6), rs.getString(7)));
                }
            }
        }
        return r;
    }

    /** Superficies del parte que se inspeccionan, según su categoría. */
    public static Superficies superficies(int idParte, Categoria c) throws SQLException {
        return Conexion.consultar(con -> superficies(con, idParte, c));
    }

    public static Superficies superficies(Connection con, int idParte, Categoria c) throws SQLException {
        Map<String, BigDecimal> m = new LinkedHashMap<>();
        BigDecimal usadas = null;
        Integer instalaciones = null;
        switch (c) {
            case MENOR -> {
                try (PreparedStatement ps = con.prepareStatement(SQL_SUP_MENOR)) {
                    ps.setInt(1, idParte);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            m.put("PROTEICAS", rs.getBigDecimal(1));
                            m.put("FORRAJES", rs.getBigDecimal(2));
                            usadas = rs.getBigDecimal(3);
                        }
                    }
                }
            }
            case LABORAL -> {
                try (PreparedStatement ps = con.prepareStatement(SQL_SUP_LABORAL)) {
                    ps.setInt(1, idParte);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            m.put("OTROS_CULTIVOS", rs.getBigDecimal(1));
                            instalaciones = rs.getInt(2);
                        }
                    }
                }
            }
            default -> {
                try (PreparedStatement ps = con.prepareStatement(SQL_SUP_RENGLONES)) {
                    ps.setInt(1, idParte);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) m.put(rs.getString(1), rs.getBigDecimal(2));
                    }
                }
            }
        }
        return new Superficies(m, usadas, instalaciones);
    }

    // ------------------------------------------------------------------ escrituras (dentro de una transacción)

    /** Estados de la orden, de su acta y de su parte; filas bloqueadas. */
    public record Estados(String orden, String acta, String parte) {}

    public static Estados bloquear(Connection con, int idOrden) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_BLOQUEAR)) {
            ps.setInt(1, idOrden);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new Estados(rs.getString(1), rs.getString(2), rs.getString(3));
            }
        }
    }

    /** Lo que la base asignó a la orden nueva. */
    public record Emitida(int id, String numero, LocalDateTime emitida) {}

    /** Inserta la orden y sus parcelas. {@code idOrigen} y {@code motivoCambio} solo al reprogramar. */
    public static Emitida insertar(Connection con, int idParte, String motivo, String justificacion, LocalDate fecha,
                                   String lugar, String representante, Integer idOrigen, String motivoCambio,
                                   List<Parcela> parcelas, String usuario) throws SQLException {
        Emitida e;
        try (PreparedStatement ps = con.prepareStatement(SQL_INSERTAR)) {
            ps.setInt(1, idParte);
            ps.setString(2, motivo);
            ps.setString(3, justificacion);
            Sql.fecha(ps, 4, fecha);
            ps.setString(5, lugar);
            ps.setString(6, representante);
            Sql.entero(ps, 7, idOrigen);
            Sql.texto(ps, 8, motivoCambio);
            ps.setString(9, usuario);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                e = new Emitida(rs.getInt(1), rs.getString(2), Sql.fechaHora(rs, "programada_en"));
            }
        }
        try (PreparedStatement ps = con.prepareStatement(SQL_PARCELA)) {
            for (Parcela p : parcelas) {
                ps.setInt(1, e.id());
                ps.setString(2, p.nombre());
                ps.setString(3, p.cultivo());
                Sql.decimal(ps, 4, p.declarada());
                ps.executeUpdate();
            }
        }
        return e;
    }

    public static void cambiarEstado(Connection con, int idOrden, String estado) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_ESTADO_ORDEN)) {
            ps.setString(1, estado);
            ps.setInt(2, idOrden);
            ps.executeUpdate();
        }
    }

    public static void medir(Connection con, int idOrden, Parcela p) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_MEDIR)) {
            Sql.decimal(ps, 1, p.medida());
            ps.setString(2, p.metodo());
            Sql.texto(ps, 3, p.observacion());
            ps.setInt(4, p.id());
            ps.setInt(5, idOrden);
            ps.executeUpdate();
        }
    }

    /** Números del acta cerrada (CNF solo si se negó a firmar) y la fecha-hora del cierre. */
    public record Cerrada(String acta, String constancia, LocalDateTime cerradaEn) {}

    public static Cerrada cerrarActa(Connection con, int idOrden, LocalDate fecha, String resultado, String nombre,
                                     String cargo, String firma, String constancia, String usuario) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_CERRAR_ACTA)) {
            Sql.fecha(ps, 1, fecha);
            ps.setString(2, resultado);
            ps.setString(3, nombre);
            ps.setString(4, cargo);
            ps.setString(5, firma);
            Sql.texto(ps, 6, constancia);
            ps.setString(7, usuario);
            ps.setInt(8, idOrden);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new Cerrada(rs.getString(1), rs.getString(2), Sql.fechaHora(rs, "registrada_en"));
            }
        }
    }

    public static void marcarAjustada(Connection con, int idOrden, String justificacion, String usuario)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_AJUSTADA)) {
            ps.setString(1, justificacion);
            ps.setString(2, usuario);
            ps.setInt(3, idOrden);
            ps.executeUpdate();
        }
    }

    /** CUS-11 VR-03: reemplaza la superficie de un cultivo del parte por la medida. */
    public static void ajustarSuperficie(Connection con, int idParte, Categoria c, String cultivo, BigDecimal ha)
            throws SQLException {
        String sql = switch (c) {
            case MENOR -> "PROTEICAS".equals(cultivo) ? SQL_AJUSTAR_PROTEINA : SQL_AJUSTAR_FORRAJE;
            case LABORAL -> SQL_AJUSTAR_LABORAL;
            default -> SQL_AJUSTAR_RENGLON;
        };
        int n;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            Sql.decimal(ps, 1, ha);
            ps.setInt(2, idParte);
            if (sql.equals(SQL_AJUSTAR_RENGLON)) ps.setString(3, cultivo);
            n = ps.executeUpdate();
        }
        if (n == 0 && sql.equals(SQL_AJUSTAR_RENGLON)) {
            try (PreparedStatement ps = con.prepareStatement(SQL_NUEVO_RENGLON)) {
                ps.setInt(1, idParte);
                ps.setString(2, cultivo);
                Sql.decimal(ps, 3, ha);
                ps.executeUpdate();
            }
        }
    }

    /** CUS-11 VR-06. */
    public static void marcarDeOficio(Connection con, int idParte) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_DE_OFICIO)) {
            ps.setInt(1, idParte);
            ps.executeUpdate();
        }
    }
}
