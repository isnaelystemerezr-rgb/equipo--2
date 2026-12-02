package alimentoanimal.datos;

import alimentoanimal.app.Configuracion;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Acceso a PostgreSQL. Cada operación abre su conexión y la cierra al terminar.
 * Las escrituras van en una sola transacción (sección 2.4) que empieza fijando app.usuario,
 * el usuario que la base anota en el historial de estados (trigger trg_historial_estado).
 */
public final class Conexion {

    /** Trabajo que se ejecuta con una conexión abierta. */
    @FunctionalInterface
    public interface Trabajo<T> {
        T ejecutar(Connection con) throws SQLException;
    }

    private Conexion() {}

    private static Connection abrir() throws SQLException {
        return DriverManager.getConnection(
                Configuracion.texto("bd.url"),
                Configuracion.texto("bd.usuario"),
                Configuracion.texto("bd.clave"));
    }

    /**
     * Conexión que queda abierta mientras dura una pantalla, para sostener una reserva (el bloqueo
     * consultivo de CUS-02). Quien la pide debe cerrarla; si la PC se apaga, el servidor la cierra
     * y la reserva se libera sola.
     */
    public static Connection dedicada() throws SQLException {
        return abrir();
    }

    /** Fija un dato de la transacción que leen los triggers (app.advertencias, app.observaciones [C8]). */
    public static void fijar(Connection con, String nombre, String valor) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT set_config(?, ?, true)")) {
            ps.setString(1, nombre);
            ps.setString(2, valor == null ? "" : valor);
            ps.execute();
        }
    }

    /** Lecturas: sin transacción explícita. */
    public static <T> T consultar(Trabajo<T> trabajo) throws SQLException {
        try (Connection con = abrir()) {
            return trabajo.ejecutar(con);
        }
    }

    /** Escrituras: una transacción; si algo falla se deshace todo. */
    public static <T> T transaccion(String usuario, Trabajo<T> trabajo) throws SQLException {
        try (Connection con = abrir()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps = con.prepareStatement("SELECT set_config('app.usuario', ?, true)")) {
                    ps.setString(1, usuario);
                    ps.execute();
                }
                T resultado = trabajo.ejecutar(con);
                con.commit();
                return resultado;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /**
     * Ejecuta el trabajo dentro de una transacción y la deshace siempre. Sirve para calcular
     * qué haría un cambio (p. ej. los plazos que recalcula un día no hábil) sin guardarlo.
     */
    public static <T> T simular(Trabajo<T> trabajo) throws SQLException {
        try (Connection con = abrir()) {
            con.setAutoCommit(false);
            try {
                return trabajo.ejecutar(con);
            } finally {
                con.rollback();
            }
        }
    }
}
