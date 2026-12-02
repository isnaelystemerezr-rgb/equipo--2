package alimentoanimal.datos;

import alimentoanimal.entidad.EntidadProductiva;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Tabla entidad_productiva (CUS-20 a CUS-25). No existe borrado: el estado Inactiva lo sustituye. */
public final class EntidadDAO {

    static final String SQL_TODAS = """
            SELECT id_entidad, codigo, nombre, tipo, municipio, telefono, correo, activa, creada_en, modificada_en
            FROM entidad_productiva ORDER BY codigo""";

    static final String SQL_POR_ID = """
            SELECT id_entidad, codigo, nombre, tipo, municipio, telefono, correo, activa, creada_en, modificada_en
            FROM entidad_productiva WHERE id_entidad = ?""";

    /** Siguiente número que dará la secuencia, sin consumirlo (el código mostrado no se consume al cancelar). */
    static final String SQL_SIGUIENTE_NUMERO = """
            SELECT CASE WHEN is_called THEN last_value + 1 ELSE last_value END FROM seq_entidad""";

    /** Otra entidad con igual nombre y municipio, sin distinguir mayúsculas ni espacios repetidos. */
    static final String SQL_DUPLICADA = """
            SELECT codigo FROM entidad_productiva
            WHERE lower(regexp_replace(nombre, '\\s+', ' ', 'g')) = lower(?) AND municipio = ? AND id_entidad <> ?""";

    static final String SQL_DUPLICADA_ACTIVA = """
            SELECT codigo FROM entidad_productiva
            WHERE lower(regexp_replace(nombre, '\\s+', ' ', 'g')) = lower(?) AND municipio = ? AND id_entidad <> ?
              AND activa""";

    /** El código EP-NNNNN y la fecha de alta los pone la base de datos; el usuario que la crea, la aplicación [C7]. */
    static final String SQL_INSERTAR = """
            INSERT INTO entidad_productiva (nombre, tipo, municipio, telefono, correo, creada_por)
            VALUES (?, ?, ?, ?, ?, ?) RETURNING codigo""";

    /**
     * Guarda los datos con el usuario y la fecha-hora de la modificación [C7], solo si la versión (fecha-hora
     * de la última modificación) es la que se leyó al abrir la entidad (VR-05 de CUS-23).
     */
    static final String SQL_ACTUALIZAR = """
            UPDATE entidad_productiva SET nombre = ?, tipo = ?, municipio = ?, telefono = ?, correo = ?,
                   modificada_por = ?, modificada_en = now()
            WHERE id_entidad = ? AND modificada_en IS NOT DISTINCT FROM CAST(? AS TIMESTAMP)""";

    /**
     * Solo cambia el estado si sigue siendo el esperado (VR-02 de CUS-24 y CUS-25); guarda el usuario y la
     * fecha-hora del cambio (paso 21 de CUS-24, paso 17 de CUS-25) [C7].
     */
    static final String SQL_CAMBIAR_ESTADO = """
            UPDATE entidad_productiva SET activa = ?, modificada_por = ?, modificada_en = now()
            WHERE id_entidad = ? AND activa = ?""";

    private EntidadDAO() {}

    private static EntidadProductiva leer(ResultSet rs) throws SQLException {
        return new EntidadProductiva(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                rs.getString(5), rs.getString(6), rs.getString(7), rs.getBoolean(8),
                fechaHora(rs.getTimestamp(9)), fechaHora(rs.getTimestamp(10)));
    }

    private static LocalDateTime fechaHora(Timestamp t) {
        return t == null ? null : t.toLocalDateTime();
    }

    public static List<EntidadProductiva> todas() throws SQLException {
        return Conexion.consultar(con -> {
            List<EntidadProductiva> lista = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(SQL_TODAS);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(leer(rs));
                }
            }
            return lista;
        });
    }

    public static EntidadProductiva porId(int id) throws SQLException {
        return Conexion.consultar(con -> porId(con, id));
    }

    /** Dentro de una transacción (paso 52 de CUS-01: la entidad sigue activa al guardar). */
    public static EntidadProductiva porId(Connection con, int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_POR_ID)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? leer(rs) : null;
            }
        }
    }

    public static long siguienteNumero() throws SQLException {
        return Conexion.consultar(con -> {
            try (PreparedStatement ps = con.prepareStatement(SQL_SIGUIENTE_NUMERO);
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        });
    }

    /**
     * Código de otra entidad (distinta de {@code idPropio}; 0 para una nueva) con el mismo nombre y municipio,
     * o null si no hay. Con {@code soloActivas} solo considera las activas (VR-03 de CUS-25).
     */
    public static String duplicada(String nombre, String municipio, int idPropio, boolean soloActivas)
            throws SQLException {
        return Conexion.consultar(con -> {
            try (PreparedStatement ps = con.prepareStatement(soloActivas ? SQL_DUPLICADA_ACTIVA : SQL_DUPLICADA)) {
                ps.setString(1, nombre);
                ps.setString(2, municipio);
                ps.setInt(3, idPropio);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getString(1) : null;
                }
            }
        });
    }

    /** Guarda la entidad nueva (Activa por defecto) y devuelve el código asignado. */
    public static String insertar(String usuario, EntidadProductiva e) throws SQLException {
        return Conexion.transaccion(usuario, con -> {
            try (PreparedStatement ps = con.prepareStatement(SQL_INSERTAR)) {
                ps.setString(1, e.nombre());
                ps.setString(2, e.tipo());
                ps.setString(3, e.municipio());
                ps.setString(4, e.telefono());
                ps.setString(5, e.correo());
                ps.setString(6, usuario);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getString(1);
                }
            }
        });
    }

    /** Devuelve false si la entidad cambió desde que se leyó {@code anterior} (su versión ya no coincide). */
    public static boolean actualizar(String usuario, EntidadProductiva anterior, EntidadProductiva nueva)
            throws SQLException {
        return Conexion.transaccion(usuario, con -> {
            try (PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR)) {
                ps.setString(1, nueva.nombre());
                ps.setString(2, nueva.tipo());
                ps.setString(3, nueva.municipio());
                ps.setString(4, nueva.telefono());
                ps.setString(5, nueva.correo());
                ps.setString(6, usuario);
                ps.setInt(7, anterior.id());
                ps.setTimestamp(8, anterior.modificadaEn() == null ? null : Timestamp.valueOf(anterior.modificadaEn()));
                return ps.executeUpdate() == 1;
            }
        });
    }

    /** Devuelve false si la entidad ya no tenía el estado esperado (otro usuario la cambió). */
    public static boolean cambiarEstado(String usuario, int id, boolean activaAhora, boolean activaNueva)
            throws SQLException {
        return Conexion.transaccion(usuario, con -> {
            try (PreparedStatement ps = con.prepareStatement(SQL_CAMBIAR_ESTADO)) {
                ps.setBoolean(1, activaNueva);
                ps.setString(2, usuario);
                ps.setInt(3, id);
                ps.setBoolean(4, activaAhora);
                return ps.executeUpdate() == 1;
            }
        });
    }
}
