package alimentoanimal.datos;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;

/**
 * Reservas mientras una pantalla está abierta (CUS-02 paso 12, CUS-07 paso 4, CUS-08 paso 5, CUS-11 paso 11): bloqueos
 * consultivos de PostgreSQL sostenidos por una conexión propia. Cerrar la conexión los libera todos; si la
 * PC se apaga, el servidor cierra la conexión y los libera solo. No usan ninguna tabla.
 */
public final class ReservaDAO {

    /** Primera clave del bloqueo: qué se reserva. La segunda es el identificador. */
    public static final int PARTE_EN_VERIFICACION = 2;     // CUS-02, id_parte
    public static final int OBJECION_EN_TRAMITE = 3;       // CUS-07 y CUS-08, id_objecion
    public static final int ACTA_EN_AJUSTE = 4;            // CUS-11, id_orden

    static final String SQL_TOMAR = """
            SELECT pg_try_advisory_lock(?, ?)""";

    private ReservaDAO() {}

    /** Resultado: la conexión que sostiene las reservas, o el identificador que ya tenía otro usuario. */
    public record Toma(Connection conexion, int ocupado) {}

    /** Reserva todos los identificadores o ninguno. */
    public static Toma tomar(int clase, Collection<Integer> ids) throws SQLException {
        Connection con = Conexion.dedicada();
        try (PreparedStatement ps = con.prepareStatement(SQL_TOMAR)) {
            for (int id : ids) {
                ps.setInt(1, clase);
                ps.setInt(2, id);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    if (!rs.getBoolean(1)) {
                        con.close();                   // libera las que ya se habían tomado
                        return new Toma(null, id);
                    }
                }
            }
            return new Toma(con, 0);
        } catch (SQLException e) {
            con.close();
            throw e;
        }
    }
}
