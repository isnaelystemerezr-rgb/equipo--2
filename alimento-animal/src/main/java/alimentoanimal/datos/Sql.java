package alimentoanimal.datos;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Ayudas para pasar valores que pueden ser null a las sentencias y leerlos de los resultados. */
final class Sql {

    private Sql() {}

    static void decimal(PreparedStatement ps, int i, BigDecimal v) throws SQLException {
        if (v == null) ps.setNull(i, Types.NUMERIC);
        else ps.setBigDecimal(i, v);
    }

    static void entero(PreparedStatement ps, int i, Integer v) throws SQLException {
        if (v == null) ps.setNull(i, Types.INTEGER);
        else ps.setInt(i, v);
    }

    static void logico(PreparedStatement ps, int i, Boolean v) throws SQLException {
        if (v == null) ps.setNull(i, Types.BOOLEAN);
        else ps.setBoolean(i, v);
    }

    static void texto(PreparedStatement ps, int i, String v) throws SQLException {
        if (v == null) ps.setNull(i, Types.VARCHAR);
        else ps.setString(i, v);
    }

    static void fecha(PreparedStatement ps, int i, LocalDate v) throws SQLException {
        if (v == null) ps.setNull(i, Types.DATE);
        else ps.setDate(i, Date.valueOf(v));
    }

    static LocalDate fecha(ResultSet rs, String columna) throws SQLException {
        Date d = rs.getDate(columna);
        return d == null ? null : d.toLocalDate();
    }

    static LocalDateTime fechaHora(ResultSet rs, String columna) throws SQLException {
        java.sql.Timestamp t = rs.getTimestamp(columna);
        return t == null ? null : t.toLocalDateTime();
    }

    static Integer entero(ResultSet rs, String columna) throws SQLException {
        int v = rs.getInt(columna);
        return rs.wasNull() ? null : v;
    }

    static Boolean logico(ResultSet rs, String columna) throws SQLException {
        boolean v = rs.getBoolean(columna);
        return rs.wasNull() ? null : v;
    }
}
