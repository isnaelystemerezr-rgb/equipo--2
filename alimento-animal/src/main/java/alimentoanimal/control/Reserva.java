package alimentoanimal.control;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Lo que una pantalla tiene reservado (un parte en verificación, objeciones en trámite). La pantalla la
 * cierra al abandonarse; cerrarla dos veces no hace nada.
 */
public final class Reserva implements AutoCloseable {

    private Connection con;

    Reserva(Connection con) {
        this.con = con;
    }

    @Override
    public void close() {
        if (con == null) {
            return;
        }
        try {
            con.close();
        } catch (SQLException e) {
            System.err.println("No se pudo liberar la reserva: " + e);
        }
        con = null;
    }
}
