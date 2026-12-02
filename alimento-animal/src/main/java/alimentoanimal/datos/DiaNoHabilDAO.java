package alimentoanimal.datos;

import alimentoanimal.entidad.DiaNoHabil;
import alimentoanimal.entidad.PlazoAfectado;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Calendario de días no hábiles (CUS-30 y CUS-31). Al agregar o eliminar un día, la base recalcula sola
 * las fechas límite de los partes con plazo abierto (trigger trg_plazos_dia); aquí se compara la fecha
 * límite de cada parte antes y después para saber cuáles cambiaron.
 */
public final class DiaNoHabilDAO {

    static final String SQL_DEL_PERIODO = """
            SELECT id_dia, fecha, descripcion FROM dia_no_habil
            WHERE eliminado_en IS NULL AND fecha >= ? AND fecha < ? ORDER BY fecha""";

    /** Versión del calendario: cambia con cualquier alta o baja (VR-07 de CUS-30). */
    static final String SQL_VERSION = """
            SELECT count(*) || '|' || COALESCE(max(creado_en)::text, '') || '|' || COALESCE(max(eliminado_en)::text, '')
            FROM dia_no_habil""";

    static final String SQL_VIGENTE_EN = """
            SELECT descripcion FROM dia_no_habil WHERE fecha = ? AND eliminado_en IS NULL""";

    static final String SQL_SIGUE_REGISTRADO = """
            SELECT count(*) FROM dia_no_habil WHERE id_dia = ? AND eliminado_en IS NULL""";

    static final String SQL_INSERTAR = """
            INSERT INTO dia_no_habil (fecha, descripcion, creado_por) VALUES (?, ?, ?)""";

    /** Eliminación lógica: se conserva el rastro (VR-05 de CUS-31). */
    static final String SQL_ELIMINAR = """
            UPDATE dia_no_habil SET eliminado_por = ?, eliminado_en = now(), motivo_eliminacion = ?
            WHERE id_dia = ? AND eliminado_en IS NULL""";

    static final String SQL_PLAZOS = """
            SELECT p.id_parte, e.nombre, p.categoria, p.periodo, p.fecha_limite_entrega
            FROM parte_primario p JOIN entidad_productiva e ON e.id_entidad = p.id_entidad
            WHERE p.estado IN ('Recibido', 'Objetado')
            ORDER BY e.nombre, p.categoria, p.periodo""";

    private DiaNoHabilDAO() {}

    public static List<DiaNoHabil> delAnio(int anio) throws SQLException {
        return Conexion.consultar(con -> {
            List<DiaNoHabil> lista = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(SQL_DEL_PERIODO)) {
                ps.setDate(1, Date.valueOf(LocalDate.of(anio, 1, 1)));
                ps.setDate(2, Date.valueOf(LocalDate.of(anio + 1, 1, 1)));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        lista.add(new DiaNoHabil(rs.getInt(1), rs.getDate(2).toLocalDate(), rs.getString(3)));
                    }
                }
            }
            return lista;
        });
    }

    public static String version() throws SQLException {
        return Conexion.consultar(DiaNoHabilDAO::version);
    }

    private static String version(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_VERSION);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getString(1);
        }
    }

    /** Descripción del día no hábil vigente en esa fecha, o null. */
    public static String vigenteEn(LocalDate fecha) throws SQLException {
        return Conexion.consultar(con -> {
            try (PreparedStatement ps = con.prepareStatement(SQL_VIGENTE_EN)) {
                ps.setDate(1, Date.valueOf(fecha));
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getString(1) : null;
                }
            }
        });
    }

    public static boolean sigueRegistrado(int idDia) throws SQLException {
        return Conexion.consultar(con -> {
            try (PreparedStatement ps = con.prepareStatement(SQL_SIGUE_REGISTRADO)) {
                ps.setInt(1, idDia);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getInt(1) == 1;
                }
            }
        });
    }

    /** Resultado de una alta o baja: si se aplicó y los partes cuya fecha límite cambió. */
    public record Cambio(boolean aplicado, List<PlazoAfectado> plazos) {}

    /** Agrega el día; con {@code guardar} false lo hace en una transacción que se deshace (solo calcula). */
    public static Cambio agregar(LocalDate fecha, String descripcion, String usuario, String version,
                                 boolean guardar) throws SQLException {
        Conexion.Trabajo<Cambio> t = con -> {
            if (version != null && !version.equals(version(con))) {
                return new Cambio(false, List.of());                   // otro usuario cambió el calendario
            }
            Map<Integer, Object[]> antes = plazos(con);
            try (PreparedStatement ps = con.prepareStatement(SQL_INSERTAR)) {
                ps.setDate(1, Date.valueOf(fecha));
                ps.setString(2, descripcion);
                ps.setString(3, usuario);
                ps.executeUpdate();
            }
            return new Cambio(true, diferencias(antes, plazos(con)));
        };
        return guardar ? Conexion.transaccion(usuario, t) : Conexion.simular(t);
    }

    /** Elimina el día; con {@code guardar} false solo calcula. No aplica si ya estaba eliminado. */
    public static Cambio eliminar(int idDia, String motivo, String usuario, boolean guardar) throws SQLException {
        Conexion.Trabajo<Cambio> t = con -> {
            Map<Integer, Object[]> antes = plazos(con);
            try (PreparedStatement ps = con.prepareStatement(SQL_ELIMINAR)) {
                ps.setString(1, usuario);
                ps.setString(2, motivo);
                ps.setInt(3, idDia);
                if (ps.executeUpdate() == 0) {
                    return new Cambio(false, List.of());
                }
            }
            return new Cambio(true, diferencias(antes, plazos(con)));
        };
        return guardar ? Conexion.transaccion(usuario, t) : Conexion.simular(t);
    }

    /** id_parte → {entidad, categoría, período, fecha límite}. */
    private static Map<Integer, Object[]> plazos(Connection con) throws SQLException {
        Map<Integer, Object[]> m = new LinkedHashMap<>();
        try (PreparedStatement ps = con.prepareStatement(SQL_PLAZOS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                m.put(rs.getInt(1), new Object[] {rs.getString(2), rs.getString(3),
                        rs.getDate(4).toLocalDate(), rs.getDate(5).toLocalDate()});
            }
        }
        return m;
    }

    private static List<PlazoAfectado> diferencias(Map<Integer, Object[]> antes, Map<Integer, Object[]> despues) {
        List<PlazoAfectado> lista = new ArrayList<>();
        antes.forEach((id, a) -> {
            Object[] d = despues.get(id);
            if (d != null && !a[3].equals(d[3])) {
                lista.add(new PlazoAfectado((String) a[0], (String) a[1], (LocalDate) a[2],
                        (LocalDate) a[3], (LocalDate) d[3]));
            }
        });
        return lista;
    }
}
