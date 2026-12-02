package alimentoanimal.datos;

import alimentoanimal.entidad.Objecion;
import alimentoanimal.entidad.ParteObjetado;
import alimentoanimal.entidad.Senalamiento;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Tablas objecion y senalamiento: objetar (CUS-03), rectificar (CUS-04), consultar vencidas (CUS-06),
 * registrar el incumplimiento (CUS-07) y conceder prórroga (CUS-08). Las fechas se comparan con la hora
 * del servidor (now()), como pide CUS-06.
 */
public final class ObjecionDAO {

    /** Parte con su última objeción, si el plazo sigue en curso y las horas completas de retraso. */
    private static final String SELECT_OBJETADO = ParteDAO.SELECT_PARTE.replace("FROM parte_primario p", """
                   , o.id_objecion, o.numero_notificacion, o.motivo_ilogico, o.motivo_ilegible, o.motivo_calculo,
                   o.motivo_documento, o.explicacion, o.fecha_hora_objecion, o.fecha_limite_rectificacion,
                   o.estado AS estado_objecion, o.prorroga_en IS NOT NULL AS prorroga, o.numero_aviso,
                   o.fecha_limite_rectificacion > now() AS en_plazo,
                   greatest(0, floor(extract(epoch FROM now() - o.fecha_limite_rectificacion) / 3600))::bigint AS horas_retraso
            FROM parte_primario p""") + """

            JOIN objecion o ON o.id_parte = p.id_parte
                           AND o.id_objecion = (SELECT max(x.id_objecion) FROM objecion x WHERE x.id_parte = p.id_parte)""";

    /** PNT-04-01: partes con la rectificación pendiente, también los que ya tienen el incumplimiento [C11]. */
    static final String SQL_POR_RECTIFICAR = SELECT_OBJETADO + """

            WHERE p.estado IN ('Objetado', 'Incumplimiento')
            ORDER BY o.fecha_limite_rectificacion""";

    /** CUS-06 VR-01: «Objetado», fecha límite vencida y sin incumplimiento; más retraso primero. */
    static final String SQL_VENCIDAS = SELECT_OBJETADO + """

            WHERE p.estado = 'Objetado' AND o.estado = 'Abierta' AND o.fecha_limite_rectificacion < now()
            ORDER BY o.fecha_limite_rectificacion""";

    static final String SQL_DE_OBJECION = SELECT_OBJETADO + """

            WHERE o.id_objecion = ?""";

    static final String SQL_CONTAR = """
            SELECT count(*) FROM objecion WHERE id_parte = ?""";

    /** CUS-03: la fecha límite es la hora de guardado más PLAZO_RECTIF_H (VR-04). El número NOB lo pone la base. */
    static final String SQL_INSERTAR = """
            INSERT INTO objecion (id_parte, motivo_ilogico, motivo_ilegible, motivo_calculo, motivo_documento,
                                  explicacion, fecha_hora_objecion, fecha_limite_rectificacion, objetada_por)
            VALUES (?, ?, ?, ?, ?, ?, now(), now() + make_interval(hours => ?), ?)
            RETURNING id_objecion, numero_notificacion, fecha_hora_objecion, fecha_limite_rectificacion""";

    static final String SQL_SENALAMIENTO = """
            INSERT INTO senalamiento (id_objecion, seccion, descripcion) VALUES (?, ?, ?)""";

    static final String SQL_SENALAMIENTOS = """
            SELECT id_senalamiento, seccion, descripcion, valor_corregido, no_aplica, justificacion_no_aplica
            FROM senalamiento WHERE id_objecion = ? ORDER BY id_senalamiento""";

    /** Estado del parte y de la objeción, bloqueados hasta el final de la transacción (VR-05 al guardar). */
    static final String SQL_BLOQUEAR = """
            SELECT p.estado, o.estado, o.prorroga_en IS NOT NULL, p.numero_registro
            FROM objecion o JOIN parte_primario p ON p.id_parte = o.id_parte
            WHERE o.id_objecion = ? FOR UPDATE OF o, p""";

    static final String SQL_BLOQUEAR_PARTE = """
            SELECT estado FROM parte_primario WHERE id_parte = ? FOR UPDATE""";

    static final String SQL_ESTADO_PARTE = """
            UPDATE parte_primario SET estado = ? WHERE id_parte = ?""";

    /** CUS-04: el número ARE lo pone la base al llenar rect_fecha_hora. */
    static final String SQL_RECTIFICAR = """
            UPDATE objecion SET estado = 'Rectificada', rect_fecha_hora = ?, rect_medio = ?, rect_registrada_por = ?
            WHERE id_objecion = ?
            RETURNING numero_acuse""";

    static final String SQL_CORREGIR = """
            UPDATE senalamiento SET valor_corregido = ?, no_aplica = ?, justificacion_no_aplica = ?
            WHERE id_senalamiento = ? AND id_objecion = ?""";

    /** CUS-07: el número AIN lo pone la base, el mismo para toda la transacción [C10]. */
    static final String SQL_INCUMPLIR = """
            UPDATE objecion SET estado = 'Incumplida', incumplida_en = now(), incumplida_por = ?, incumplimiento_obs = ?
            WHERE id_objecion = ?
            RETURNING numero_aviso, incumplida_en""";

    /** CUS-08: la nueva fecha límite es la hora de guardado más las horas concedidas (VR-02). */
    static final String SQL_PRORROGAR = """
            UPDATE objecion SET prorroga_horas = ?, prorroga_observacion = ?, prorroga_por = ?, prorroga_en = now(),
                                fecha_limite_rectificacion = now() + make_interval(hours => ?)
            WHERE id_objecion = ?
            RETURNING fecha_limite_rectificacion""";

    private ObjecionDAO() {}

    // ------------------------------------------------------------------ lecturas

    private static ParteObjetado leer(ResultSet rs) throws SQLException {
        Objecion o = new Objecion(rs.getInt("id_objecion"), rs.getString("numero_notificacion"),
                new boolean[] {rs.getBoolean("motivo_ilogico"), rs.getBoolean("motivo_ilegible"),
                        rs.getBoolean("motivo_calculo"), rs.getBoolean("motivo_documento")},
                rs.getString("explicacion"), Sql.fechaHora(rs, "fecha_hora_objecion"),
                Sql.fechaHora(rs, "fecha_limite_rectificacion"), rs.getString("estado_objecion"),
                rs.getBoolean("prorroga"), rs.getString("numero_aviso"));
        return new ParteObjetado(ParteDAO.leer(rs), o, rs.getBoolean("en_plazo"), rs.getLong("horas_retraso"));
    }

    private static List<ParteObjetado> lista(String sql) throws SQLException {
        return Conexion.consultar(con -> {
            List<ParteObjetado> r = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) r.add(leer(rs));
            }
            return r;
        });
    }

    public static List<ParteObjetado> porRectificar() throws SQLException {
        return lista(SQL_POR_RECTIFICAR);
    }

    public static List<ParteObjetado> vencidas() throws SQLException {
        return lista(SQL_VENCIDAS);
    }

    public static ParteObjetado deObjecion(int idObjecion) throws SQLException {
        return Conexion.consultar(con -> deObjecion(con, idObjecion));
    }

    public static ParteObjetado deObjecion(Connection con, int idObjecion) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_DE_OBJECION)) {
            ps.setInt(1, idObjecion);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? leer(rs) : null;
            }
        }
    }

    /** Cuántas objeciones tuvo ya el parte (CUS-03, CA-05). */
    public static int contar(int idParte) throws SQLException {
        return Conexion.consultar(con -> contar(con, idParte));
    }

    public static int contar(Connection con, int idParte) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_CONTAR)) {
            ps.setInt(1, idParte);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public static List<Senalamiento> senalamientos(int idObjecion) throws SQLException {
        return Conexion.consultar(con -> senalamientos(con, idObjecion));
    }

    public static List<Senalamiento> senalamientos(Connection con, int idObjecion) throws SQLException {
        List<Senalamiento> r = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(SQL_SENALAMIENTOS)) {
            ps.setInt(1, idObjecion);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    r.add(new Senalamiento(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                            rs.getBoolean(5), rs.getString(6)));
                }
            }
        }
        return r;
    }

    // ------------------------------------------------------------------ escrituras (dentro de una transacción)

    /** Estado actual del parte, con la fila bloqueada hasta el final de la transacción. */
    public static String bloquearParte(Connection con, int idParte) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_BLOQUEAR_PARTE)) {
            ps.setInt(1, idParte);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    /** Estado del parte y de la objeción, si ya tiene prórroga y el n.º del parte; filas bloqueadas. */
    public record Estados(String parte, String objecion, boolean prorroga, String numeroParte) {}

    public static Estados bloquear(Connection con, int idObjecion) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_BLOQUEAR)) {
            ps.setInt(1, idObjecion);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new Estados(rs.getString(1), rs.getString(2), rs.getBoolean(3), rs.getString(4));
            }
        }
    }

    /** Cambia el estado del parte; el trigger anota el historial con app.usuario y app.observaciones. */
    public static void cambiarEstado(Connection con, int idParte, String estado) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_ESTADO_PARTE)) {
            ps.setString(1, estado);
            ps.setInt(2, idParte);
            ps.executeUpdate();
        }
    }

    /** Lo que la base asignó a la objeción nueva. */
    public record Emitida(int id, String numero, LocalDateTime emitida, LocalDateTime fechaLimite) {}

    public static Emitida insertar(Connection con, int idParte, boolean[] motivos, String explicacion, int horasPlazo,
                                   String usuario) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_INSERTAR)) {
            ps.setInt(1, idParte);
            for (int i = 0; i < 4; i++) ps.setBoolean(2 + i, motivos[i]);
            ps.setString(6, explicacion);
            ps.setInt(7, horasPlazo);
            ps.setString(8, usuario);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new Emitida(rs.getInt(1), rs.getString(2), rs.getTimestamp(3).toLocalDateTime(),
                        rs.getTimestamp(4).toLocalDateTime());
            }
        }
    }

    public static void insertarSenalamiento(Connection con, int idObjecion, String seccion, String descripcion)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_SENALAMIENTO)) {
            ps.setInt(1, idObjecion);
            ps.setString(2, seccion);
            ps.setString(3, descripcion);
            ps.executeUpdate();
        }
    }

    /** CUS-04: marca la objeción «Rectificada» y devuelve el número ARE. */
    public static String rectificar(Connection con, int idObjecion, LocalDateTime recepcion, String medio, String usuario)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_RECTIFICAR)) {
            ps.setTimestamp(1, Timestamp.valueOf(recepcion));
            ps.setString(2, medio);
            ps.setString(3, usuario);
            ps.setInt(4, idObjecion);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getString(1);
            }
        }
    }

    public static void corregir(Connection con, int idObjecion, Senalamiento s) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_CORREGIR)) {
            Sql.texto(ps, 1, s.valorCorregido());
            ps.setBoolean(2, s.noAplica());
            Sql.texto(ps, 3, s.justificacion());
            ps.setInt(4, s.id());
            ps.setInt(5, idObjecion);
            ps.executeUpdate();
        }
    }

    /** Número de aviso y momento del incumplimiento. */
    public record Incumplida(String aviso, LocalDateTime en) {}

    public static Incumplida incumplir(Connection con, int idObjecion, String observacion, String usuario)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_INCUMPLIR)) {
            ps.setString(1, usuario);
            ps.setString(2, observacion);
            ps.setInt(3, idObjecion);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new Incumplida(rs.getString(1), rs.getTimestamp(2).toLocalDateTime());
            }
        }
    }

    /** CUS-08: guarda la prórroga y devuelve la nueva fecha límite. */
    public static LocalDateTime prorrogar(Connection con, int idObjecion, int horas, String observacion, String usuario)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_PRORROGAR)) {
            ps.setInt(1, horas);
            ps.setString(2, observacion);
            ps.setString(3, usuario);
            ps.setInt(4, horas);
            ps.setInt(5, idObjecion);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getTimestamp(1).toLocalDateTime();
            }
        }
    }
}
