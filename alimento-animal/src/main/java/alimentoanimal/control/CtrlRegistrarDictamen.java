package alimentoanimal.control;

import alimentoanimal.datos.AdjuntoDAO;
import alimentoanimal.datos.Conexion;
import alimentoanimal.datos.DocumentoDAO;
import alimentoanimal.datos.InformeDAO;
import alimentoanimal.datos.ParametroDAO;
import alimentoanimal.documentos.ConstanciaDictamen;
import alimentoanimal.entidad.Adjunto;
import alimentoanimal.entidad.Convocatoria;
import alimentoanimal.entidad.Informe;
import alimentoanimal.entidad.TipoDocumento;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * CUS-16 Registrar dictamen del CTA. Favorable o con observaciones: informe «Avalado»; No favorable: vuelve a
 * «Borrador» para ajustarlo en CUS-14; conserva su número IPP y, al cerrarlo de nuevo, sus documentos se guardan
 * como versión siguiente [C14]. Errores: E-1601 leer, E-1602 registrar.
 */
public class CtrlRegistrarDictamen {

    public static final int QUORUM = 3, MAX_ARCHIVOS = 5, MAX_MB = 10;

    public static boolean tienePermiso(String opcion) {
        return Autorizacion.coordinador(opcion);
    }

    /** Paso 3: convocatorias «Vigente» sin dictamen. */
    public List<Convocatoria> vigentes() throws ErrorSistema {
        try {
            return InformeDAO.convocatorias().stream().filter(c -> c.estado().equals("Vigente")).toList();
        } catch (SQLException e) {
            throw new ErrorSistema("E-1601", e);
        }
    }

    /** VR-06: dd/mm/aaaa, ≥ fecha de la convocatoria, ≤ hoy (MSG-16-02). */
    public static LocalDate fecha(String texto, Convocatoria c) {
        LocalDate f = Formato.fecha(texto);
        return f == null || f.isBefore(c.fechaHora().toLocalDate()) || f.isAfter(LocalDate.now()) ? null : f;
    }

    public int plazoHoras() {
        try {
            BigDecimal v = ParametroDAO.vigente("PLAZO_DICTAMEN_H");
            return v == null ? 48 : v.intValue();
        } catch (SQLException e) {
            return 48;
        }
    }

    /** VR-02: hoy > fecha de la sesión (a la hora convocada) + PLAZO_DICTAMEN_H. */
    public boolean fueraDePlazo(LocalDate sesion, Convocatoria c) {
        return LocalDateTime.now().isAfter(LocalDateTime.of(sesion, c.fechaHora().toLocalTime()).plusHours(plazoHoras()));
    }

    /** Paso 10 (MSG-16-20 y repetidos) y paso 11 (VR-01, MSG-16-03 y MSG-16-04): null si hay quórum. */
    public static String errorAsistentes(List<Convocatoria.Participante> asistentes) {
        Set<String> vistos = new HashSet<>();
        boolean nutricion = false, suelos = false;
        for (Convocatoria.Participante p : asistentes) {
            String n = Formato.texto(p.nombre());
            if (!n.matches(CtrlConvocarCta.PATRON_NOMBRE) || p.especialidad() == null) return Mensajes.texto("MSG-16-20");
            if (!vistos.add(n.toLowerCase())) return Mensajes.texto("MSG-15-07", "nombre", n);
            nutricion |= "Nutricion animal".equals(p.especialidad());
            suelos |= "Suelos".equals(p.especialidad());
        }
        if (asistentes.size() < QUORUM) return Mensajes.texto("MSG-16-03");
        if (!nutricion || !suelos) return Mensajes.texto("MSG-16-04");
        return null;
    }

    /** Pasos 18-19: PDF, JPG o PNG hasta 10 MB, máximo 5 (MSG-16-09). */
    public ReglasArchivo.Revisado revisarArchivo(List<Adjunto> actuales, TipoDocumento tipo, String nombre, byte[] contenido) {
        return ReglasArchivo.revisar(actuales, tipo, nombre, contenido, MAX_ARCHIVOS, MAX_MB, "MSG-16-09", "MSG-16-09",
                Set.of("PDF", "JPG", "PNG"));
    }

    public record Registrado(String numero, String archivo, byte[] pdf, boolean yaNoVigente) {}

    /** Pasos 28 a 33 en una transacción con la convocatoria y el informe bloqueados. */
    public Registrado registrar(Convocatoria c, LocalDate fecha, List<Convocatoria.Participante> asistentes, String sentido,
                                String fundamentacion, String observaciones, boolean fuera, String justificacion,
                                List<Adjunto> acta, String usuario) throws ErrorSistema {
        try {
            return Conexion.transaccion(usuario, con -> {
                String[] estados = InformeDAO.bloquearSesion(con, c.id());
                if (!"Vigente".equals(estados[0])) return new Registrado(null, null, null, true);
                for (Convocatoria.Participante p : asistentes) {
                    InformeDAO.asistente(con, c.id(), new Convocatoria.Participante(Formato.texto(p.nombre()), p.especialidad(),
                            p.institucion() == null || Formato.texto(p.institucion()).length() < 3 ? "—" : p.institucion(), true, p.firmo()));
                }
                for (Adjunto a : acta) AdjuntoDAO.insertarDe(con, "id_sesion", c.id(), a, usuario);
                InformeDAO.dictaminar(con, c.id(), fecha, sentido, Formato.texto(fundamentacion),
                        Formato.texto(observaciones).isEmpty() ? null : Formato.texto(observaciones), fuera,
                        fuera ? Formato.texto(justificacion) : null, usuario);
                InformeDAO.cambiarEstado(con, c.idInforme(), sentido.equals("No favorable") ? "Borrador" : "Avalado");
                Convocatoria d = InformeDAO.convocatoria(con, c.id());
                Informe i = InformeDAO.informe(con, c.idInforme());
                byte[] pdf = ConstanciaDictamen.pdf(d, i, acta);
                String archivo = d.numeroDictamen() + ".pdf";
                DocumentoDAO.insertarDe(con, "id_sesion", "DOC-16-01", d.numeroDictamen(), c.id(), archivo, "PDF", pdf, usuario);
                return new Registrado(d.numeroDictamen(), archivo, pdf, false);
            });
        } catch (SQLException e) {
            throw new ErrorSistema("E-1602", e);
        }
    }
}
