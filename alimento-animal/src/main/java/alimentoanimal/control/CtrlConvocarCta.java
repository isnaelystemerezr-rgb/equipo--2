package alimentoanimal.control;

import alimentoanimal.datos.Conexion;
import alimentoanimal.datos.DocumentoDAO;
import alimentoanimal.datos.InformeDAO;
import alimentoanimal.datos.ParametroDAO;
import alimentoanimal.documentos.CitacionCta;
import alimentoanimal.entidad.Convocatoria;
import alimentoanimal.entidad.Informe;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * CUS-15 Registrar convocatoria del CTA. Se convocan los informes que CUS-14 dejó «Cerrado» (el «informe borrador»
 * de la especificación: generado y pendiente del aval del CTA). Errores del sistema: E-1501 leer, E-1502 registrar,
 * E-1503 anular.
 */
public class CtrlConvocarCta {

    /** Nombre del experto (15.05) y de cada asistente (16.03): 5–80 letras, espacios, punto y guion. */
    public static final String PATRON_NOMBRE = "[A-Za-zÁÉÍÓÚÜáéíóúüÑñ .-]{5,80}";

    public static boolean tienePermiso(String opcion) {
        return Autorizacion.coordinador(opcion);
    }

    /** Paso 3: informes «Cerrado» pendientes de convocar o de dictamen. */
    public List<Informe> informes() throws ErrorSistema {
        try {
            return InformeDAO.informes().stream().filter(i -> i.estado().equals("Cerrado")).toList();
        } catch (SQLException e) {
            throw new ErrorSistema("E-1501", e);
        }
    }

    public static String texto(Informe i) {
        return i.numero() + " – Informe provincial " + i.periodo() + " – " + Formato.fecha(i.fechaElaboracion());
    }

    /** Paso 7 (VR-06): número de la convocatoria «Vigente» del informe, o null. */
    public String vigente(int idInforme) throws ErrorSistema {
        try {
            return InformeDAO.vigente(idInforme);
        } catch (SQLException e) {
            throw new ErrorSistema("E-1501", e);
        }
    }

    public int diasMaximos() {
        try {
            BigDecimal v = ParametroDAO.vigente("DIAS_MAX_CONVOCATORIA");
            return v == null ? 90 : v.intValue();
        } catch (SQLException e) {
            return 90;
        }
    }

    /** VR-01: dd/mm/aaaa, hoy ≤ fecha ≤ hoy + DIAS_MAX_CONVOCATORIA (MSG-15-02). */
    public LocalDate fecha(String texto) {
        LocalDate f = Formato.fecha(texto);
        LocalDate hoy = LocalDate.now();
        return f == null || f.isBefore(hoy) || f.isAfter(hoy.plusDays(diasMaximos())) ? null : f;
    }

    /** VR-02: hh:mm de 00:00 a 23:59 (MSG-15-03). */
    public static LocalTime hora(String texto) {
        String t = Formato.texto(texto);
        if (!t.matches("([01]\\d|2[0-3]):[0-5]\\d")) return null;
        return LocalTime.parse(t);
    }

    /** VR-05: texto sin ser solo espacios, con su longitud. */
    public static boolean longitud(String texto, int min, int max) {
        String t = Formato.texto(texto);
        return t.length() >= min && t.length() <= max;
    }

    /** Pasos 12 y 17 (VR-03, VR-04): errores de los expertos (filas nombre, especialidad, institución). */
    public static List<String> erroresExpertos(List<Convocatoria.Participante> expertos) {
        List<String> e = new ArrayList<>();
        Set<String> vistos = new HashSet<>();
        int completas = 0;
        boolean nutricion = false, suelos = false;
        for (Convocatoria.Participante p : expertos) {
            String nombre = Formato.texto(p.nombre());
            if (!nombre.matches(PATRON_NOMBRE)) e.add(Mensajes.texto("MSG-15-08"));
            if (p.especialidad() == null) e.add(Mensajes.texto("MSG-15-09"));
            if (!longitud(p.institucion(), 3, 80)) e.add(Mensajes.texto("MSG-15-10"));
            if (!nombre.isEmpty() && !vistos.add(nombre.toLowerCase())) e.add(Mensajes.texto("MSG-15-07", "nombre", nombre));
            if (nombre.matches(PATRON_NOMBRE) && p.especialidad() != null && longitud(p.institucion(), 3, 80)) completas++;
            nutricion |= "Nutricion animal".equals(p.especialidad());
            suelos |= "Suelos".equals(p.especialidad());
        }
        if (completas < 3) e.add(Mensajes.texto("MSG-15-05"));
        else if (!nutricion || !suelos) e.add(Mensajes.texto("MSG-15-06"));
        return e.stream().distinct().toList();
    }

    /** Lo que devuelve el registro: el número y la citación, o la convocatoria vigente que lo impidió (VR-06). */
    public record Registrada(int id, String numero, String archivo, byte[] pdf, String vigente) {}

    /** Pasos 19 y 24 a 27 en una transacción, con el informe bloqueado. */
    public Registrada registrar(Informe informe, LocalDateTime fechaHora, String lugar, String orden,
                                List<Convocatoria.Participante> expertos, String usuario) throws ErrorSistema {
        try {
            return Conexion.transaccion(usuario, con -> {
                String estado = InformeDAO.bloquear(con, informe.id());
                String vigente = InformeDAO.vigente(con, informe.id());
                if (!"Cerrado".equals(estado) || vigente != null) {
                    return new Registrada(0, null, null, null, vigente == null ? "—" : vigente);
                }
                List<Convocatoria.Participante> limpios = expertos.stream().map(p -> new Convocatoria.Participante(
                        Formato.texto(p.nombre()), p.especialidad(), Formato.texto(p.institucion()), false, false)).toList();
                int id = InformeDAO.insertarSesion(con, informe.id(), fechaHora, Formato.texto(lugar), Formato.texto(orden),
                        limpios, usuario);
                Convocatoria c = InformeDAO.convocatoria(con, id);
                byte[] pdf = CitacionCta.pdf(c, informe);
                String archivo = c.numero() + ".pdf";
                DocumentoDAO.insertarDe(con, "id_sesion", "DOC-15-01", c.numero(), id, archivo, "PDF", pdf, usuario);
                return new Registrada(id, c.numero(), archivo, pdf, null);
            });
        } catch (SQLException e) {
            throw new ErrorSistema("E-1502", e);
        }
    }

    // ------------------------------------------------------------------ PNT-15-02

    public List<Convocatoria> convocatorias() throws ErrorSistema {
        try {
            return InformeDAO.convocatorias();
        } catch (SQLException e) {
            throw new ErrorSistema("E-1501", e);
        }
    }

    /** Paso 35: la citación guardada {nombre, contenido}. */
    public Object[] citacion(String numero) throws ErrorSistema {
        try {
            return DocumentoDAO.contenido("DOC-15-01", numero, "PDF");
        } catch (SQLException e) {
            throw new ErrorSistema("E-1501", e);
        }
    }

    /** Paso 40: anula si sigue «Vigente»; false si ya no lo estaba. */
    public boolean anular(int idSesion, String motivo, String usuario) throws ErrorSistema {
        try {
            return Conexion.transaccion(usuario, con -> {
                if (!"Vigente".equals(InformeDAO.bloquearSesion(con, idSesion)[0])) return false;
                InformeDAO.anular(con, idSesion, Formato.texto(motivo));
                return true;
            });
        } catch (SQLException e) {
            throw new ErrorSistema("E-1503", e);
        }
    }
}
