package alimentoanimal.datos;

import alimentoanimal.entidad.Balance;
import alimentoanimal.entidad.Categoria;
import alimentoanimal.entidad.Convocatoria;
import alimentoanimal.entidad.Informe;
import alimentoanimal.entidad.Parte;
import alimentoanimal.entidad.Remision;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tablas informe_provincial, informe_parte e informe_balance (CUS-14, CUS-17), cta_sesion y cta_participante
 * (CUS-15, CUS-16) e informe_remision (CUS-18, CUS-19). Los números IPP, IOF, CTA, DCT, RMS y EVA los pone la base.
 */
public final class InformeDAO {

    static final String COLUMNAS_INFORME = """
            SELECT id_informe, numero_informe, anio_inicio, anio_meta, norma_meta_vacuno, norma_meta_menor, ugm_meta_vacuno,
                   ugm_meta_menor, justificacion_metas, texto_introduccion, texto_analisis, texto_conclusiones,
                   texto_omisiones, fecha_elaboracion, estado, numero_oficial, fecha_oficial, elaborado_por
            FROM informe_provincial""";

    static final String SQL_INFORMES = COLUMNAS_INFORME + """

            ORDER BY anio_inicio DESC, anio_meta DESC, id_informe DESC""";

    static final String SQL_INFORME = COLUMNAS_INFORME + """

            WHERE id_informe = ?""";

    static final String SQL_INSERTAR = """
            INSERT INTO informe_provincial (anio_inicio, anio_meta, elaborado_por) VALUES (?, ?, ?) RETURNING id_informe""";

    /** CUS-14: guarda metas, textos y fecha del borrador. */
    static final String SQL_GUARDAR = """
            UPDATE informe_provincial
            SET norma_meta_vacuno = ?, norma_meta_menor = ?, ugm_meta_vacuno = ?, ugm_meta_menor = ?, justificacion_metas = ?,
                texto_introduccion = ?, texto_analisis = ?, texto_conclusiones = ?, texto_omisiones = ?,
                fecha_elaboracion = COALESCE(?, fecha_elaboracion)
            WHERE id_informe = ? AND estado = 'Borrador'""";

    static final String SQL_BLOQUEAR = """
            SELECT estado FROM informe_provincial WHERE id_informe = ? FOR UPDATE""";

    static final String SQL_ESTADO = """
            UPDATE informe_provincial SET estado = ? WHERE id_informe = ?""";

    /** CUS-14: el número IPP lo asigna trg_num_09_ipp al dejar «Borrador». */
    static final String SQL_CERRAR = """
            UPDATE informe_provincial SET estado = 'Cerrado' WHERE id_informe = ? RETURNING numero_informe""";

    /** CUS-17: el número IOF lo asigna trg_num_10_iof al poner la fecha oficial (solo la primera vez). */
    static final String SQL_OFICIAL = """
            UPDATE informe_provincial SET fecha_oficial = CURRENT_DATE WHERE id_informe = ? AND fecha_oficial IS NULL""";

    static final String SQL_SELECCION_INICIALIZADA = """
            SELECT seleccion_inicializada FROM informe_provincial WHERE id_informe = ?""";

    static final String SQL_MARCAR_SELECCION = """
            UPDATE informe_provincial SET seleccion_inicializada = true WHERE id_informe = ?""";

    static final String SQL_INCLUIDOS = """
            SELECT id_parte FROM informe_parte WHERE id_informe = ? ORDER BY id_parte""";

    static final String SQL_BORRAR_INCLUIDOS = """
            DELETE FROM informe_parte WHERE id_informe = ?""";

    static final String SQL_INCLUIR = """
            INSERT INTO informe_parte (id_informe, id_parte) VALUES (?, ?)""";

    /** Partes «Verificado» cuyo período cae entre el año de inicio y el año meta. */
    static final String SQL_VERIFICADOS = ParteDAO.SELECT_PARTE + """

            WHERE p.estado = 'Verificado' AND extract(year FROM p.periodo) BETWEEN ? AND ?
            ORDER BY e.nombre, p.categoria, p.periodo""";

    /** Categorías que corresponden a cada entidad activa: las de los partes que ha registrado alguna vez. */
    static final String SQL_CATEGORIAS_ENTIDAD = """
            SELECT DISTINCT e.id_entidad, e.nombre, p.categoria
            FROM entidad_productiva e JOIN parte_primario p ON p.id_entidad = e.id_entidad
            WHERE e.activa ORDER BY e.nombre, p.categoria""";

    /** CUS-12 V-F: partes del período y la categoría que aún no están «Verificado» ni cerrados por incumplimiento. */
    static final String SQL_PENDIENTES = """
            SELECT count(*) FROM parte_primario
            WHERE categoria = ? AND estado IN ('Recibido', 'Objetado', 'En inspeccion')
              AND extract(year FROM periodo) BETWEEN ? AND ?""";

    /** CUS-12 V-A: totales consolidados por concepto que calcula la base para los partes indicados. */
    static final String SQL_TOTALES = """
            SELECT concepto, COALESCE(sum(cantidad), 0), COALESCE(sum(superficie_ha), 0) FROM parte_renglon
            WHERE id_parte IN (%s) GROUP BY concepto ORDER BY concepto""";

    static final String SQL_BORRAR_BALANCE = """
            DELETE FROM informe_balance WHERE id_informe = ?""";

    static final String SQL_BALANCE = """
            INSERT INTO informe_balance (id_informe, tabla, renglon, %s, incremento_pct) VALUES (?, ?, ?, ?, ?)""";

    static final String SQL_LEER_BALANCE = """
            SELECT tabla, renglon, cabezas, ugm, alimento_tn, superficie_ha, produccion_tn, valor_cup, plazas, incremento_pct
            FROM informe_balance WHERE id_informe = ? ORDER BY tabla, ctid""";

    static final Set<String> COLUMNAS_BALANCE = Set.of("cabezas", "ugm", "alimento_tn", "superficie_ha", "produccion_tn",
            "valor_cup", "plazas");

    // CUS-15 y CUS-16
    static final String SQL_SESIONES = """
            SELECT s.id_sesion, s.numero_convocatoria, s.id_informe,
                   COALESCE(i.numero_informe, 'Borrador') || ' – Informe ' || i.anio_inicio || '–' || i.anio_meta AS informe,
                   s.fecha_hora_sesion, s.lugar, s.orden_dia, s.estado, s.motivo_anulacion, s.registrada_en, s.numero_dictamen,
                   s.fecha_dictamen, s.sentido, s.fundamentacion, s.observaciones_dictamen, s.fuera_de_plazo,
                   s.justificacion_extemporanea, s.dictaminada_por, s.dictaminada_en
            FROM cta_sesion s JOIN informe_provincial i ON i.id_informe = s.id_informe""";

    static final String SQL_PARTICIPANTES = """
            SELECT nombre, especialidad, institucion, asistio, firmo_acta FROM cta_participante
            WHERE id_sesion = ? ORDER BY id_participante""";

    static final String SQL_VIGENTE = """
            SELECT numero_convocatoria FROM cta_sesion WHERE id_informe = ? AND estado = 'Vigente'""";

    static final String SQL_INSERTAR_SESION = """
            INSERT INTO cta_sesion (id_informe, fecha_hora_sesion, lugar, orden_dia, registrada_por) VALUES (?, ?, ?, ?, ?)
            RETURNING id_sesion""";

    static final String SQL_PARTICIPANTE = """
            INSERT INTO cta_participante (id_sesion, nombre, especialidad, institucion, asistio, firmo_acta)
            VALUES (?, ?, ?, ?, ?, ?)""";

    static final String SQL_ASISTIO = """
            UPDATE cta_participante SET asistio = true, firmo_acta = ?, especialidad = ?
            WHERE id_sesion = ? AND lower(nombre) = lower(?)""";

    static final String SQL_BLOQUEAR_SESION = """
            SELECT s.estado, i.estado FROM cta_sesion s JOIN informe_provincial i ON i.id_informe = s.id_informe
            WHERE s.id_sesion = ? FOR UPDATE OF s, i""";

    static final String SQL_ANULAR = """
            UPDATE cta_sesion SET estado = 'Anulada', motivo_anulacion = ? WHERE id_sesion = ?""";

    /** CUS-16: el número DCT lo asigna trg_num_12_dct; trg_quorum comprueba RN-15 con los asistentes. */
    static final String SQL_DICTAMEN = """
            UPDATE cta_sesion
            SET fecha_dictamen = ?, sentido = ?, fundamentacion = ?, observaciones_dictamen = ?, fuera_de_plazo = ?,
                justificacion_extemporanea = ?, acta_confirmada = true, dictaminada_por = ?, dictaminada_en = now(),
                estado = 'Dictaminada'
            WHERE id_sesion = ?""";

    // CUS-18 y CUS-19
    static final String SQL_REMISIONES = """
            SELECT r.id_remision, r.numero_remision, r.id_informe, i.numero_oficial, i.fecha_oficial, r.organismo, r.nombre_otro,
                   r.fecha_remision, r.medio, r.descripcion_medio, r.numero_oficio, r.registrado_en, r.numero_evaluacion,
                   r.fecha_evaluacion, r.numero_documento, r.resultado, r.observaciones_evaluacion
            FROM informe_remision r JOIN informe_provincial i ON i.id_informe = r.id_informe
            ORDER BY r.id_remision""";

    static final String SQL_INSERTAR_REMISION = """
            INSERT INTO informe_remision (id_informe, organismo, nombre_otro, fecha_remision, medio, descripcion_medio,
                                          numero_oficio, registrado_por)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            RETURNING id_remision, numero_remision""";

    static final String SQL_EVALUAR = """
            UPDATE informe_remision
            SET fecha_evaluacion = ?, numero_documento = ?, resultado = ?, observaciones_evaluacion = ?, evaluada_por = ?,
                evaluada_en = now()
            WHERE id_remision = ? AND fecha_evaluacion IS NULL
            RETURNING numero_evaluacion""";

    static final String SQL_RESULTADOS = """
            SELECT resultado FROM informe_remision WHERE id_informe = ?""";

    private InformeDAO() {}

    // ------------------------------------------------------------------ informe

    private static Informe leer(ResultSet rs) throws SQLException {
        return new Informe(rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getInt(4), rs.getBigDecimal(5), rs.getBigDecimal(6),
                rs.getBigDecimal(7), rs.getBigDecimal(8), rs.getString(9), rs.getString(10), rs.getString(11), rs.getString(12),
                rs.getString(13), Sql.fecha(rs, "fecha_elaboracion"), rs.getString(15), rs.getString(16),
                Sql.fecha(rs, "fecha_oficial"), rs.getString(18));
    }

    public static List<Informe> informes() throws SQLException {
        return Conexion.consultar(con -> {
            List<Informe> r = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(SQL_INFORMES); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) r.add(leer(rs));
            }
            return r;
        });
    }

    public static Informe informe(int id) throws SQLException {
        return Conexion.consultar(con -> informe(con, id));
    }

    public static Informe informe(Connection con, int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_INFORME)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? leer(rs) : null;
            }
        }
    }

    public static int insertar(Connection con, int inicio, int meta, String usuario) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_INSERTAR)) {
            ps.setInt(1, inicio);
            ps.setInt(2, meta);
            ps.setString(3, usuario);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Guarda metas y textos del borrador; false si el informe ya no es editable. */
    public static boolean guardar(Connection con, Informe i) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_GUARDAR)) {
            Sql.decimal(ps, 1, i.normaVacuno());
            Sql.decimal(ps, 2, i.normaMenor());
            Sql.decimal(ps, 3, i.ugmVacuno());
            Sql.decimal(ps, 4, i.ugmMenor());
            Sql.texto(ps, 5, i.justificacionMetas());
            Sql.texto(ps, 6, i.introduccion());
            Sql.texto(ps, 7, i.analisis());
            Sql.texto(ps, 8, i.conclusiones());
            Sql.texto(ps, 9, i.omisiones());
            Sql.fecha(ps, 10, i.fechaElaboracion());
            ps.setInt(11, i.id());
            return ps.executeUpdate() == 1;
        }
    }

    public static String bloquear(Connection con, int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_BLOQUEAR)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    public static void cambiarEstado(Connection con, int id, String estado) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_ESTADO)) {
            ps.setString(1, estado);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    public static String cerrar(Connection con, int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_CERRAR)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getString(1);
            }
        }
    }

    /** Asigna la fecha oficial (y con ella el número IOF) la primera vez; devuelve el número. */
    public static String oficial(Connection con, int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_OFICIAL)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
        return informe(con, id).numeroOficial();
    }

    public static boolean seleccionInicializada(Connection con, int idInforme) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_SELECCION_INICIALIZADA)) {
            ps.setInt(1, idInforme);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        }
    }

    public static void marcarSeleccion(Connection con, int idInforme) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_MARCAR_SELECCION)) {
            ps.setInt(1, idInforme);
            ps.executeUpdate();
        }
    }

    public static List<Integer> incluidos(int idInforme) throws SQLException {
        return Conexion.consultar(con -> incluidos(con, idInforme));
    }

    public static List<Integer> incluidos(Connection con, int idInforme) throws SQLException {
        List<Integer> r = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(SQL_INCLUIDOS)) {
            ps.setInt(1, idInforme);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) r.add(rs.getInt(1));
            }
        }
        return r;
    }

    public static void incluir(Connection con, int idInforme, List<Integer> partes) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_BORRAR_INCLUIDOS)) {
            ps.setInt(1, idInforme);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = con.prepareStatement(SQL_INCLUIR)) {
            for (int p : partes) {
                ps.setInt(1, idInforme);
                ps.setInt(2, p);
                ps.executeUpdate();
            }
        }
    }

    public static List<Parte> verificados(int desde, int hasta) throws SQLException {
        return Conexion.consultar(con -> verificados(con, desde, hasta));
    }

    public static List<Parte> verificados(Connection con, int desde, int hasta) throws SQLException {
        List<Parte> r = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(SQL_VERIFICADOS)) {
            ps.setInt(1, desde);
            ps.setInt(2, hasta);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) r.add(ParteDAO.leer(rs));
            }
        }
        return r;
    }

    /** Entidad activa – categoría que le corresponde: {id_entidad, nombre, categoría}. */
    public static List<Object[]> categoriasPorEntidad() throws SQLException {
        return Conexion.consultar(InformeDAO::categoriasPorEntidad);
    }

    public static List<Object[]> categoriasPorEntidad(Connection con) throws SQLException {
        List<Object[]> r = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(SQL_CATEGORIAS_ENTIDAD); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) r.add(new Object[] {rs.getInt(1), rs.getString(2), Categoria.deCodigo(rs.getString(3))});
        }
        return r;
    }

    public static int pendientes(Categoria c, int desde, int hasta) throws SQLException {
        return Conexion.consultar(con -> pendientes(con, c, desde, hasta));
    }

    public static int pendientes(Connection con, Categoria c, int desde, int hasta) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_PENDIENTES)) {
            ps.setString(1, c.codigo());
            ps.setInt(2, desde);
            ps.setInt(3, hasta);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Concepto → {Σ cantidad, Σ superficie} de los partes indicados, sumados por la base. */
    public static Map<String, BigDecimal[]> totales(List<Integer> partes) throws SQLException {
        return Conexion.consultar(con -> totales(con, partes));
    }

    public static Map<String, BigDecimal[]> totales(Connection con, List<Integer> partes) throws SQLException {
        StringBuilder ids = new StringBuilder();
        for (int id : partes) ids.append(ids.length() == 0 ? "" : ",").append(id);
        Map<String, BigDecimal[]> r = new LinkedHashMap<>();
        try (PreparedStatement ps = con.prepareStatement(String.format(SQL_TOTALES, ids));
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) r.put(rs.getString(1), new BigDecimal[] {rs.getBigDecimal(2), rs.getBigDecimal(3)});
        }
        return r;
    }

    /** Guarda las tablas calculadas: una fila por indicador con la meta y su %, y otra «(base)» con el promedio. */
    public static void guardarBalances(Connection con, int idInforme, List<Balance> tablas) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_BORRAR_BALANCE)) {
            ps.setInt(1, idInforme);
            ps.executeUpdate();
        }
        for (Balance b : tablas) {
            for (Balance.Indicador x : b.indicadores()) {
                if (!COLUMNAS_BALANCE.contains(x.columna())) throw new IllegalArgumentException(x.columna());
                try (PreparedStatement ps = con.prepareStatement(String.format(SQL_BALANCE, x.columna()))) {
                    ps.setInt(1, idInforme);
                    ps.setInt(2, b.numero());
                    ps.setString(3, x.nombre());
                    Sql.decimal(ps, 4, x.meta());
                    Sql.decimal(ps, 5, x.pct());
                    ps.executeUpdate();
                    ps.setString(3, x.nombre() + " (base)");
                    Sql.decimal(ps, 4, x.base());
                    Sql.decimal(ps, 5, null);
                    ps.executeUpdate();
                }
            }
        }
    }

    /** Lee las tablas guardadas: tabla → indicador → {columna, meta, base, pct}. */
    public static Map<Integer, Map<String, Object[]>> balances(int idInforme) throws SQLException {
        return Conexion.consultar(con -> {
            Map<Integer, Map<String, Object[]>> r = new LinkedHashMap<>();
            String[] cols = {"cabezas", "ugm", "alimento_tn", "superficie_ha", "produccion_tn", "valor_cup", "plazas"};
            try (PreparedStatement ps = con.prepareStatement(SQL_LEER_BALANCE)) {
                ps.setInt(1, idInforme);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String renglon = rs.getString(2);
                        boolean base = renglon.endsWith(" (base)");
                        String nombre = base ? renglon.substring(0, renglon.length() - 7) : renglon;
                        Object[] x = r.computeIfAbsent(rs.getInt(1), k -> new LinkedHashMap<>())
                                .computeIfAbsent(nombre, k -> new Object[4]);
                        for (int i = 0; i < cols.length; i++) {
                            BigDecimal v = rs.getBigDecimal(3 + i);
                            if (v != null) {
                                x[0] = cols[i];
                                x[base ? 2 : 1] = v;
                            }
                        }
                        if (!base) x[3] = rs.getBigDecimal(10);
                    }
                }
            }
            return r;
        });
    }

    // ------------------------------------------------------------------ CTA

    private static List<Convocatoria> sesiones(Connection con, String condicion, Integer id) throws SQLException {
        List<Convocatoria> r = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(SQL_SESIONES + condicion)) {
            if (id != null) ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    r.add(new Convocatoria(rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getString(4),
                            Sql.fechaHora(rs, "fecha_hora_sesion"), rs.getString(6), rs.getString(7), rs.getString(8),
                            rs.getString(9), Sql.fechaHora(rs, "registrada_en"), rs.getString(11), Sql.fecha(rs, "fecha_dictamen"),
                            rs.getString(13), rs.getString(14), rs.getString(15), rs.getBoolean(16), rs.getString(17),
                            rs.getString(18), Sql.fechaHora(rs, "dictaminada_en"), new ArrayList<>()));
                }
            }
        }
        for (Convocatoria c : r) {
            try (PreparedStatement ps = con.prepareStatement(SQL_PARTICIPANTES)) {
                ps.setInt(1, c.id());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        c.participantes().add(new Convocatoria.Participante(rs.getString(1), rs.getString(2), rs.getString(3),
                                rs.getBoolean(4), rs.getBoolean(5)));
                    }
                }
            }
        }
        return r;
    }

    public static List<Convocatoria> convocatorias() throws SQLException {
        return Conexion.consultar(con -> sesiones(con, "\nORDER BY s.id_sesion DESC", null));
    }

    public static Convocatoria convocatoria(Connection con, int id) throws SQLException {
        return sesiones(con, "\nWHERE s.id_sesion = ?", id).get(0);
    }

    public static String vigente(Connection con, int idInforme) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_VIGENTE)) {
            ps.setInt(1, idInforme);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    public static String vigente(int idInforme) throws SQLException {
        return Conexion.consultar(con -> vigente(con, idInforme));
    }

    public static int insertarSesion(Connection con, int idInforme, LocalDateTime fechaHora, String lugar, String orden,
                                     List<Convocatoria.Participante> expertos, String usuario) throws SQLException {
        int id;
        try (PreparedStatement ps = con.prepareStatement(SQL_INSERTAR_SESION)) {
            ps.setInt(1, idInforme);
            ps.setTimestamp(2, Timestamp.valueOf(fechaHora));
            ps.setString(3, lugar);
            ps.setString(4, orden);
            ps.setString(5, usuario);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                id = rs.getInt(1);
            }
        }
        for (Convocatoria.Participante p : expertos) insertarParticipante(con, id, p);
        return id;
    }

    static void insertarParticipante(Connection con, int idSesion, Convocatoria.Participante p) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_PARTICIPANTE)) {
            ps.setInt(1, idSesion);
            ps.setString(2, p.nombre());
            ps.setString(3, p.especialidad());
            ps.setString(4, p.institucion());
            ps.setBoolean(5, p.asistio());
            ps.setBoolean(6, p.firmo());
            ps.executeUpdate();
        }
    }

    /** Estados de la sesión y de su informe, con las filas bloqueadas: {sesión, informe}. */
    public static String[] bloquearSesion(Connection con, int idSesion) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_BLOQUEAR_SESION)) {
            ps.setInt(1, idSesion);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new String[] {rs.getString(1), rs.getString(2)};
            }
        }
    }

    public static void anular(Connection con, int idSesion, String motivo) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_ANULAR)) {
            ps.setString(1, motivo);
            ps.setInt(2, idSesion);
            ps.executeUpdate();
        }
    }

    /** Marca la asistencia de un convocado o agrega al asistente que no estaba convocado. */
    public static void asistente(Connection con, int idSesion, Convocatoria.Participante p) throws SQLException {
        int n;
        try (PreparedStatement ps = con.prepareStatement(SQL_ASISTIO)) {
            ps.setBoolean(1, p.firmo());
            ps.setString(2, p.especialidad());
            ps.setInt(3, idSesion);
            ps.setString(4, p.nombre());
            n = ps.executeUpdate();
        }
        if (n == 0) insertarParticipante(con, idSesion, p);
    }

    public static void dictaminar(Connection con, int idSesion, LocalDate fecha, String sentido, String fundamentacion,
                                  String observaciones, boolean fueraDePlazo, String justificacion, String usuario)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_DICTAMEN)) {
            Sql.fecha(ps, 1, fecha);
            ps.setString(2, sentido);
            ps.setString(3, fundamentacion);
            Sql.texto(ps, 4, observaciones);
            ps.setBoolean(5, fueraDePlazo);
            Sql.texto(ps, 6, justificacion);
            ps.setString(7, usuario);
            ps.setInt(8, idSesion);
            ps.executeUpdate();
        }
    }

    // ------------------------------------------------------------------ remisiones y evaluaciones

    public static List<Remision> remisiones() throws SQLException {
        return Conexion.consultar(InformeDAO::remisiones);
    }

    public static List<Remision> remisiones(Connection con) throws SQLException {
        List<Remision> r = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(SQL_REMISIONES); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                r.add(new Remision(rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getString(4), Sql.fecha(rs, "fecha_oficial"),
                        rs.getString(6), rs.getString(7), Sql.fecha(rs, "fecha_remision"), rs.getString(9), rs.getString(10),
                        rs.getString(11), Sql.fechaHora(rs, "registrado_en"), rs.getString(13), Sql.fecha(rs, "fecha_evaluacion"),
                        rs.getString(15), rs.getString(16), rs.getString(17)));
            }
        }
        return r;
    }

    /** {id_remision, numero_remision}. */
    public static Object[] remitir(Connection con, int idInforme, String organismo, String nombreOtro, LocalDate fecha,
                                   String medio, String descripcion, String oficio, String usuario) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_INSERTAR_REMISION)) {
            ps.setInt(1, idInforme);
            ps.setString(2, organismo);
            Sql.texto(ps, 3, nombreOtro);
            Sql.fecha(ps, 4, fecha);
            ps.setString(5, medio);
            Sql.texto(ps, 6, descripcion);
            ps.setString(7, oficio);
            ps.setString(8, usuario);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new Object[] {rs.getInt(1), rs.getString(2)};
            }
        }
    }

    /** El número EVA, o null si la remisión ya tenía evaluación. */
    public static String evaluar(Connection con, int idRemision, LocalDate fecha, String documento, String resultado,
                                 String observaciones, String usuario) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_EVALUAR)) {
            Sql.fecha(ps, 1, fecha);
            Sql.texto(ps, 2, documento);
            ps.setString(3, resultado);
            Sql.texto(ps, 4, observaciones);
            ps.setString(5, usuario);
            ps.setInt(6, idRemision);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    /** Resultados de las evaluaciones de las remisiones del informe (null = sin evaluar). */
    public static List<String> resultados(Connection con, int idInforme) throws SQLException {
        List<String> r = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(SQL_RESULTADOS)) {
            ps.setInt(1, idInforme);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) r.add(rs.getString(1));
            }
        }
        return r;
    }
}
