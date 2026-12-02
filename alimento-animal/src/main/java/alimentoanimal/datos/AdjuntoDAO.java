package alimentoanimal.datos;

import alimentoanimal.entidad.Adjunto;
import alimentoanimal.entidad.TipoDocumento;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Tabla adjunto [C1]: el archivo se guarda en la base; tamaño y huella los calcula ella. Solo inserción. */
public final class AdjuntoDAO {

    static final String SQL_INSERTAR = """
            INSERT INTO adjunto (id_parte, tipo, nombre_archivo, extension, contenido, subido_por)
            VALUES (?, ?, ?, ?, ?, ?)
            RETURNING id_adjunto, tamano_bytes, hash_sha256""";

    static final String SQL_INSERTAR_DE_OBJECION = """
            INSERT INTO adjunto (id_objecion, tipo, nombre_archivo, extension, contenido, subido_por)
            VALUES (?, ?, ?, ?, ?, ?)
            RETURNING id_adjunto, tamano_bytes, hash_sha256""";

    static final String SQL_INSERTAR_DE_ORDEN = """
            INSERT INTO adjunto (id_orden, tipo, nombre_archivo, extension, contenido, subido_por)
            VALUES (?, ?, ?, ?, ?, ?)
            RETURNING id_adjunto, tamano_bytes, hash_sha256""";

    /** Lista de un parte sin traer el contenido. */
    static final String SQL_DE_PARTE = """
            SELECT id_adjunto, tipo, nombre_archivo, extension, tamano_bytes, hash_sha256
            FROM adjunto WHERE id_parte = ? ORDER BY id_adjunto""";

    static final String SQL_CONTENIDO = """
            SELECT contenido FROM adjunto WHERE id_adjunto = ?""";

    private AdjuntoDAO() {}

    /** Guarda un adjunto del parte dentro de la transacción y devuelve cómo quedó (con tamaño y huella). */
    public static Adjunto insertar(Connection con, int idParte, Adjunto a, String usuario) throws SQLException {
        return insertar(con, SQL_INSERTAR, idParte, a, usuario);
    }

    /** La planilla rectificada de CUS-04 se asocia a la objeción que responde. */
    public static Adjunto insertarDeObjecion(Connection con, int idObjecion, Adjunto a, String usuario) throws SQLException {
        return insertar(con, SQL_INSERTAR_DE_OBJECION, idObjecion, a, usuario);
    }

    /** CUS-16 (acta del CTA, id_sesion) y CUS-19 (documento de evaluación, id_remision). */
    public static Adjunto insertarDe(Connection con, String columna, int id, Adjunto a, String usuario) throws SQLException {
        if (!columna.equals("id_sesion") && !columna.equals("id_remision")) throw new IllegalArgumentException(columna);
        return insertar(con, SQL_INSERTAR_DE_ORDEN.replace("id_orden", columna), id, a, usuario);
    }

    /** El acta firmada de CUS-10 se asocia a la orden de inspección. */
    public static Adjunto insertarDeOrden(Connection con, int idOrden, Adjunto a, String usuario) throws SQLException {
        return insertar(con, SQL_INSERTAR_DE_ORDEN, idOrden, a, usuario);
    }

    private static Adjunto insertar(Connection con, String sql, int id, Adjunto a, String usuario) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setString(2, a.tipo().name());
            ps.setString(3, a.nombre());
            ps.setString(4, a.extension());
            ps.setBytes(5, a.contenido());
            ps.setString(6, usuario);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new Adjunto(rs.getLong(1), a.tipo(), a.nombre(), a.extension(), rs.getLong(2), rs.getString(3), null);
            }
        }
    }

    public static List<Adjunto> deParte(int idParte) throws SQLException {
        return Conexion.consultar(con -> {
            List<Adjunto> lista = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(SQL_DE_PARTE)) {
                ps.setInt(1, idParte);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        lista.add(new Adjunto(rs.getLong(1), TipoDocumento.valueOf(rs.getString(2)), rs.getString(3),
                                rs.getString(4), rs.getLong(5), rs.getString(6), null));
                    }
                }
            }
            return lista;
        });
    }

    public static byte[] contenido(long idAdjunto) throws SQLException {
        return Conexion.consultar(con -> {
            try (PreparedStatement ps = con.prepareStatement(SQL_CONTENIDO)) {
                ps.setLong(1, idAdjunto);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getBytes(1) : null;
                }
            }
        });
    }
}
