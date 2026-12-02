package alimentoanimal.datos;

import alimentoanimal.entidad.ParametroNormativo;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Parámetros normativos y su historial (CUS-26 a CUS-29). */
public final class ParametroDAO {

    static final String SQL_VIGENTE = """
            SELECT valor FROM v_parametro_vigente WHERE clave = ?""";

    /** Valor vigente, valor programado (el primero con vigencia posterior a hoy) y versión de cada parámetro. */
    static final String SQL_LISTA = """
            SELECT v.clave, v.grupo, v.nombre, v.unidad, v.valor, v.vigente_desde,
                   f.valor AS valor_programado, f.vigente_desde AS programado_desde,
                   (SELECT max(p.vigente_desde) FROM parametro_normativo p WHERE p.clave = v.clave) AS ultima_vigencia,
                   (SELECT max(p.registrado_en) FROM parametro_normativo p WHERE p.clave = v.clave) AS version
            FROM v_parametro_vigente v
            LEFT JOIN LATERAL (
                SELECT p.valor, p.vigente_desde FROM parametro_normativo p
                WHERE p.clave = v.clave AND p.vigente_desde > CURRENT_DATE
                ORDER BY p.vigente_desde LIMIT 1) f ON true""";

    static final String SQL_VERSION = """
            SELECT max(registrado_en) FROM parametro_normativo WHERE clave = ?""";

    /** El nuevo valor hereda grupo, nombre y unidad de la fila vigente: solo cambian valor, vigencia y motivo. */
    static final String SQL_INSERTAR = """
            INSERT INTO parametro_normativo (clave, grupo, nombre, valor, unidad, vigente_desde, motivo, usuario_da)
            SELECT clave, grupo, nombre, ?, unidad, ?, ?, ? FROM v_parametro_vigente WHERE clave = ?""";

    static final String SQL_HISTORIAL = """
            SELECT registrado_en, clave, valor_anterior, valor_nuevo, vigente_desde, usuario_da, motivo
            FROM v_historial_parametro
            WHERE registrado_en >= ? AND registrado_en < ? AND (clave = ? OR ? = '*')
            ORDER BY registrado_en DESC, clave""";

    static final String SQL_HISTORIAL_DIAS = """
            SELECT fecha_hora, accion, fecha, descripcion, usuario_da, motivo
            FROM v_historial_dia_no_habil
            WHERE fecha_hora >= ? AND fecha_hora < ?
            ORDER BY fecha_hora DESC""";

    private ParametroDAO() {}

    public static BigDecimal vigente(String clave) throws SQLException {
        return Conexion.consultar(con -> {
            try (PreparedStatement ps = con.prepareStatement(SQL_VIGENTE)) {
                ps.setString(1, clave);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("No existe el parámetro " + clave);
                    }
                    return rs.getBigDecimal(1);
                }
            }
        });
    }

    /** Valores vigentes de varias claves; las que no existen no aparecen en el resultado. */
    public static Map<String, BigDecimal> vigentes(Collection<String> claves) throws SQLException {
        Map<String, BigDecimal> m = new LinkedHashMap<>();
        for (ParametroNormativo p : todos()) {
            if (claves.contains(p.clave())) {
                m.put(p.clave(), p.valor());
            }
        }
        return m;
    }

    public static List<ParametroNormativo> todos() throws SQLException {
        return Conexion.consultar(ParametroDAO::todos);
    }

    /** Misma lectura usando la transacción del llamador (CUS-14: cálculo y cierre atómicos). */
    public static List<ParametroNormativo> todos(Connection con) throws SQLException {
        List<ParametroNormativo> lista = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(SQL_LISTA);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Date prog = rs.getDate("programado_desde");
                lista.add(new ParametroNormativo(rs.getString("clave"), rs.getString("grupo"),
                        rs.getString("nombre"), rs.getString("unidad"), rs.getBigDecimal("valor"),
                        rs.getDate("vigente_desde").toLocalDate(), rs.getBigDecimal("valor_programado"),
                        prog == null ? null : prog.toLocalDate(),
                        rs.getDate("ultima_vigencia").toLocalDate(),
                        rs.getTimestamp("version").toLocalDateTime()));
            }
        }
        return lista;
    }

    public static LocalDateTime version(Connection con, String clave) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_VERSION)) {
            ps.setString(1, clave);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getTimestamp(1).toLocalDateTime();
            }
        }
    }

    public static void insertar(Connection con, String clave, BigDecimal valor, LocalDate vigenteDesde,
                                String motivo, String usuario) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_INSERTAR)) {
            ps.setBigDecimal(1, valor);
            ps.setDate(2, Date.valueOf(vigenteDesde));
            ps.setString(3, motivo);
            ps.setString(4, usuario);
            ps.setString(5, clave);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("No existe el parámetro " + clave);
            }
        }
    }

    /** Fila del historial de parámetros, todavía con los valores como números. */
    public record Cambio(LocalDateTime fechaHora, String clave, BigDecimal anterior, BigDecimal nuevo,
                         LocalDate vigenteDesde, String usuario, String motivo) {}

    /** Cambios registrados entre {@code desde} 00:00 y {@code hasta} 23:59; {@code clave} «*» = todos. */
    public static List<Cambio> historial(String clave, LocalDate desde, LocalDate hasta) throws SQLException {
        return Conexion.consultar(con -> {
            List<Cambio> lista = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(SQL_HISTORIAL)) {
                ps.setTimestamp(1, Timestamp.valueOf(desde.atStartOfDay()));
                ps.setTimestamp(2, Timestamp.valueOf(hasta.plusDays(1).atStartOfDay()));
                ps.setString(3, clave);
                ps.setString(4, clave);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        lista.add(new Cambio(rs.getTimestamp(1).toLocalDateTime(), rs.getString(2),
                                rs.getBigDecimal(3), rs.getBigDecimal(4), rs.getDate(5).toLocalDate(),
                                rs.getString(6), rs.getString(7)));
                    }
                }
            }
            return lista;
        });
    }

    /** Fila de v_historial_dia_no_habil: acción «Adicionar» o «Eliminar». */
    public record CambioDia(LocalDateTime fechaHora, String accion, LocalDate fecha, String descripcion,
                            String usuario, String motivo) {}

    /** Altas y bajas de días no hábiles registradas en el período (CUS-29, paso 17). */
    public static List<CambioDia> historialDias(LocalDate desde, LocalDate hasta) throws SQLException {
        return Conexion.consultar(con -> {
            List<CambioDia> lista = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(SQL_HISTORIAL_DIAS)) {
                ps.setTimestamp(1, Timestamp.valueOf(desde.atStartOfDay()));
                ps.setTimestamp(2, Timestamp.valueOf(hasta.plusDays(1).atStartOfDay()));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        lista.add(new CambioDia(rs.getTimestamp(1).toLocalDateTime(), rs.getString(2),
                                rs.getDate(3).toLocalDate(), rs.getString(4), rs.getString(5), rs.getString(6)));
                    }
                }
            }
            return lista;
        });
    }
}
