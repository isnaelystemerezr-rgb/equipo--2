package alimentoanimal.datos;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Tabla documento_generado [C9]: los documentos DOC-NN-nn que emite el sistema, guardados tal como se
 * entregaron. Solo inserción. DOC-01-01 a DOC-04-01 se asocian al parte; DOC-07-01, que cubre varias
 * objeciones, se guarda una vez asociado a la primera, y las demás lo encuentran por su número de aviso [C10].
 * DOC-09-01, DOC-10-01 y DOC-10-02 se asocian a la orden de inspección (que pertenece a un parte).
 */
public final class DocumentoDAO {

    static final String SQL_INSERTAR_DE_PARTE = """
            INSERT INTO documento_generado (tipo, numero, id_parte, nombre_archivo, formato, contenido, generado_por)
            VALUES (?, ?, ?, ?, ?, ?, ?)""";

    static final String SQL_INSERTAR_DE_OBJECION = """
            INSERT INTO documento_generado (tipo, numero, id_objecion, nombre_archivo, formato, contenido, generado_por)
            VALUES (?, ?, ?, ?, ?, ?, ?)""";

    /** CUS-09 y CUS-10: la orden, el acta y la constancia de negativa se asocian a la orden de inspección. */
    static final String SQL_INSERTAR_DE_ORDEN = """
            INSERT INTO documento_generado (tipo, numero, id_orden, nombre_archivo, formato, contenido, generado_por)
            VALUES (?, ?, ?, ?, ?, ?, ?)""";

    private DocumentoDAO() {}

    /** Guarda el documento dentro de la transacción que lo originó. */
    public static void insertarDeParte(Connection con, String tipo, String numero, int idParte, String nombreArchivo,
                                       String formato, byte[] contenido, String usuario) throws SQLException {
        insertar(con, SQL_INSERTAR_DE_PARTE, tipo, numero, idParte, nombreArchivo, formato, contenido, usuario);
    }

    public static void insertarDeObjecion(Connection con, String tipo, String numero, int idObjecion, String nombreArchivo,
                                          String formato, byte[] contenido, String usuario) throws SQLException {
        insertar(con, SQL_INSERTAR_DE_OBJECION, tipo, numero, idObjecion, nombreArchivo, formato, contenido, usuario);
    }

    public static void insertarDeOrden(Connection con, String tipo, String numero, int idOrden, String nombreArchivo,
                                       String formato, byte[] contenido, String usuario) throws SQLException {
        insertar(con, SQL_INSERTAR_DE_ORDEN, tipo, numero, idOrden, nombreArchivo, formato, contenido, usuario);
    }

    /**
     * CUS-14 a CUS-19: documento del informe (id_informe), de la sesión del CTA (id_sesion) o de la remisión
     * (id_remision). [C14] Si ya existe uno con el mismo tipo, número y formato (informe oficial regenerado, informe
     * cerrado de nuevo tras un dictamen No favorable) se guarda como la versión siguiente.
     */
    static final String SQL_INSERTAR_VERSION = """
            INSERT INTO documento_generado (tipo, numero, %s, nombre_archivo, formato, contenido, generado_por, version)
            SELECT ?, ?, ?, ?, ?, ?, ?, COALESCE(MAX(version), 0) + 1
            FROM documento_generado WHERE tipo = ? AND numero = ? AND formato = ?""";

    public static void insertarDe(Connection con, String columna, String tipo, String numero, int id, String nombreArchivo,
                                  String formato, byte[] contenido, String usuario) throws SQLException {
        if (!java.util.Set.of("id_informe", "id_sesion", "id_remision").contains(columna)) throw new IllegalArgumentException(columna);
        try (PreparedStatement ps = con.prepareStatement(String.format(SQL_INSERTAR_VERSION, columna))) {
            ps.setString(1, tipo);
            ps.setString(2, numero);
            ps.setInt(3, id);
            ps.setString(4, nombreArchivo);
            ps.setString(5, formato);
            ps.setBytes(6, contenido);
            ps.setString(7, usuario);
            ps.setString(8, tipo);
            ps.setString(9, numero);
            ps.setString(10, formato);
            ps.executeUpdate();
        }
    }

    /** [C14] La última versión emitida. */
    static final String SQL_CONTENIDO = """
            SELECT nombre_archivo, contenido FROM documento_generado WHERE tipo = ? AND numero = ? AND formato = ?
            ORDER BY version DESC LIMIT 1""";

    /** Un documento ya emitido, para volver a descargarlo: {nombre, contenido} o null. */
    public static Object[] contenido(String tipo, String numero, String formato) throws SQLException {
        return Conexion.consultar(con -> {
            try (PreparedStatement ps = con.prepareStatement(SQL_CONTENIDO)) {
                ps.setString(1, tipo);
                ps.setString(2, numero);
                ps.setString(3, formato);
                try (java.sql.ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? new Object[] {rs.getString(1), rs.getBytes(2)} : null;
                }
            }
        });
    }

    private static void insertar(Connection con, String sql, String tipo, String numero, int id, String nombreArchivo,
                                 String formato, byte[] contenido, String usuario) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, tipo);
            ps.setString(2, numero);
            ps.setInt(3, id);
            ps.setString(4, nombreArchivo);
            ps.setString(5, formato);
            ps.setBytes(6, contenido);
            ps.setString(7, usuario);
            ps.executeUpdate();
        }
    }
}
