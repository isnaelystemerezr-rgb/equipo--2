package alimentoanimal.datos;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

/** Tabla registro_acceso: intentos de acceso, accesos denegados y la sesión abierta (CUS-32 y CUS-33). */
public final class RegistroAccesoDAO {

    static final String SQL_INTENTO = """
            INSERT INTO registro_acceso (usuario_da, acceso, resultado)
            VALUES (?, ?, ?)""";

    static final String SQL_DENEGADO = """
            INSERT INTO registro_acceso (usuario_da, acceso, resultado, opcion)
            VALUES (?, ?, 'Acceso denegado', ?)""";

    static final String SQL_EXPIRAR_INACTIVAS = """
            UPDATE registro_acceso SET cerrada_en = now(), motivo_cierre = 'Expirada'
            WHERE resultado = 'Sesion abierta' AND cerrada_en IS NULL
              AND ultima_actividad < now() - (SELECT valor FROM v_parametro_vigente WHERE clave = 'TIMEOUT_SESION_MIN') * INTERVAL '1 minute'""";

    static final String SQL_SESION_ABIERTA = """
            SELECT fecha_hora FROM registro_acceso
            WHERE lower(usuario_da) = lower(?) AND resultado = 'Sesion abierta' AND cerrada_en IS NULL""";

    static final String SQL_CERRAR_OTRA = """
            UPDATE registro_acceso SET cerrada_en = now(), motivo_cierre = 'Cerrada desde otro equipo'
            WHERE lower(usuario_da) = lower(?) AND resultado = 'Sesion abierta' AND cerrada_en IS NULL""";

    static final String SQL_ABRIR = """
            INSERT INTO registro_acceso (usuario_da, acceso, resultado, ultima_actividad)
            VALUES (?, ?, 'Sesion abierta', now())
            RETURNING id_acceso""";

    static final String SQL_LATIDO = """
            UPDATE registro_acceso SET ultima_actividad = now()
            WHERE id_acceso = ? AND cerrada_en IS NULL""";

    static final String SQL_CERRAR = """
            UPDATE registro_acceso SET cerrada_en = now(), motivo_cierre = ?
            WHERE id_acceso = ? AND cerrada_en IS NULL""";

    private RegistroAccesoDAO() {}

    /** Intento que no abre sesión: credenciales inválidas, cuenta bloqueada, sin grupo, etc. */
    public static void intento(String usuario, String acceso, String resultado) throws SQLException {
        Conexion.consultar(con -> {
            try (PreparedStatement ps = con.prepareStatement(SQL_INTENTO)) {
                ps.setString(1, usuario);
                ps.setString(2, acceso);
                ps.setString(3, resultado);
                return ps.executeUpdate();
            }
        });
    }

    /** Acceso a una opción sin el rol requerido (VEN-NN-91). */
    public static void denegado(String usuario, String acceso, String opcion) throws SQLException {
        Conexion.consultar(con -> {
            try (PreparedStatement ps = con.prepareStatement(SQL_DENEGADO)) {
                ps.setString(1, usuario);
                ps.setString(2, acceso);
                ps.setString(3, opcion);
                return ps.executeUpdate();
            }
        });
    }

    /**
     * Cierra como «Expirada» las sesiones sin actividad dentro del límite (p. ej. de una PC que se apagó)
     * y devuelve la fecha de inicio de la sesión abierta de la cuenta, o null si no tiene.
     */
    public static LocalDateTime sesionAbierta(String usuario) throws SQLException {
        return Conexion.consultar(con -> {
            try (PreparedStatement ps = con.prepareStatement(SQL_EXPIRAR_INACTIVAS)) {
                ps.executeUpdate();
            }
            try (PreparedStatement ps = con.prepareStatement(SQL_SESION_ABIERTA)) {
                ps.setString(1, usuario);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getTimestamp(1).toLocalDateTime() : null;
                }
            }
        });
    }

    /** Abre la sesión; con {@code cerrarOtra} invalida antes la otra sesión de la cuenta (VEN-32-05). */
    public static long abrir(String usuario, String acceso, boolean cerrarOtra) throws SQLException {
        return Conexion.transaccion(usuario, con -> {
            if (cerrarOtra) {
                try (PreparedStatement ps = con.prepareStatement(SQL_CERRAR_OTRA)) {
                    ps.setString(1, usuario);
                    ps.executeUpdate();
                }
            }
            try (PreparedStatement ps = con.prepareStatement(SQL_ABRIR)) {
                ps.setString(1, usuario);
                ps.setString(2, acceso);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getLong(1);
                }
            }
        });
    }

    /** Renueva la última actividad. Devuelve false si la sesión ya estaba cerrada (desde otro equipo). */
    public static boolean latido(long idAcceso) throws SQLException {
        return Conexion.consultar(con -> {
            try (PreparedStatement ps = con.prepareStatement(SQL_LATIDO)) {
                ps.setLong(1, idAcceso);
                return ps.executeUpdate() == 1;
            }
        });
    }

    /** Motivo: «Cierre voluntario» o «Expirada». */
    public static void cerrar(long idAcceso, String motivo) throws SQLException {
        Conexion.consultar(con -> {
            try (PreparedStatement ps = con.prepareStatement(SQL_CERRAR)) {
                ps.setString(1, motivo);
                ps.setLong(2, idAcceso);
                return ps.executeUpdate();
            }
        });
    }
}
