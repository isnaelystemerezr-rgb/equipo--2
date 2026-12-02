package alimentoanimal.control;

import alimentoanimal.app.Sesion;
import alimentoanimal.datos.AdjuntoDAO;
import alimentoanimal.datos.Conexion;
import alimentoanimal.datos.DocumentoDAO;
import alimentoanimal.datos.EntidadDAO;
import alimentoanimal.datos.ParteDAO;
import alimentoanimal.datos.ReservaDAO;
import alimentoanimal.documentos.ConstanciaVerificacion;
import alimentoanimal.entidad.Adjunto;
import alimentoanimal.entidad.DetalleParte;
import alimentoanimal.entidad.EntidadProductiva;
import alimentoanimal.entidad.Parte;
import alimentoanimal.entidad.Renglon;
import alimentoanimal.entidad.Rol;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * CUS-02 Verificar parte primario. Lista los partes «Recibido», reserva el elegido mientras se verifica,
 * valida la lista de comprobación (VR-01 a VR-03) y, con «Verificado» y CUS-12 sin discrepancias, deja el
 * parte verificado con su constancia DOC-02-01 (VR-05, pasos 33 a 36). «Objetar» y «Requiere inspección»
 * siguen en CUS-03 y CUS-09. Errores del sistema: E-0201 (guardar) y E-0202 (lecturas).
 */
public class CtrlVerificarParte {

    /** Los 4 puntos de la lista 3.04, en el orden de las columnas chk_* de parte_primario. */
    public static final List<String> PUNTOS = List.of(
            "Identificación: la entidad, la categoría y el período coinciden con la planilla",
            "Documentos: están adjuntos los documentos exigidos y son legibles",
            "Cifras: los datos registrados coinciden con los de la planilla",
            "Certificaciones: las certificaciones exigidas por la categoría son válidas");

    /** Lista 3.06. */
    public enum Resultado {
        VERIFICADO("Verificado"), OBJETAR("Objetar"), INSPECCION("Requiere inspección");

        public final String texto;

        Resultado(String texto) {
            this.texto = texto;
        }

        @Override
        public String toString() {
            return texto;
        }
    }

    public static final String TODOS = "Todos";
    public static final String EN_PLAZO = "En plazo";
    public static final String FUERA_DE_PLAZO = "FUERA DE PLAZO";

    /** Paso 2: solo el grupo Especialista (MSG-02-13). */
    public static boolean tienePermiso(String opcion) {
        return Autorizacion.tieneRol(Rol.ESPECIALISTA, opcion);
    }

    // ------------------------------------------------------------------ PNT-02-01

    /** Paso 4: entidades activas del filtro 2.01, ordenadas por nombre. */
    public List<EntidadProductiva> entidades() throws ErrorSistema {
        try {
            List<EntidadProductiva> r = new ArrayList<>();
            for (EntidadProductiva e : EntidadDAO.todas()) {
                if (e.activa()) r.add(e);
            }
            r.sort(Comparator.comparing(e -> Formato.clave(e.nombre())));
            return r;
        } catch (SQLException e) {
            throw error(2, e);
        }
    }

    /** Paso 3. */
    public List<Parte> pendientes() throws ErrorSistema {
        try {
            return ParteDAO.recibidos();
        } catch (SQLException e) {
            throw error(2, e);
        }
    }

    /** Paso 7: el período 2.02, si se escribió, debe ser mm/aaaa con mes 01-12 y no futuro. */
    public static boolean periodoValido(String texto, LocalDate hoy) {
        String t = Formato.texto(texto);
        return t.isEmpty() || (periodo(t) != null && !periodo(t).isAfter(YearMonth.from(hoy)));
    }

    static YearMonth periodo(String t) {
        if (!t.matches("(0[1-9]|1[0-2])/\\d{4}")) {
            return null;
        }
        return YearMonth.of(Integer.parseInt(t.substring(3)), Integer.parseInt(t.substring(0, 2)));
    }

    /** Paso 8: filtros combinados con Y; {@code idEntidad} 0 = «Todas». Conserva el orden. */
    public static List<Parte> filtrar(List<Parte> partes, int idEntidad, String periodo, String indicador) {
        YearMonth p = Formato.texto(periodo).isEmpty() ? null : periodo(Formato.texto(periodo));
        List<Parte> r = new ArrayList<>();
        for (Parte x : partes) {
            if (idEntidad != 0 && x.idEntidad() != idEntidad) continue;
            if (p != null && !x.periodo().equals(p)) continue;
            if (EN_PLAZO.equals(indicador) && x.fueraDePlazo()) continue;
            if (FUERA_DE_PLAZO.equals(indicador) && !x.fueraDePlazo()) continue;
            r.add(x);
        }
        return r;
    }

    // ------------------------------------------------------------------ reserva (pasos 11-12, 35, 45)

    /** Resultado de abrir un parte: reservado, o el estado que impide verificarlo (VEN-02-04). */
    public record Apertura(Parte parte, Reserva reserva, String estadoActual) {}

    /** Pasos 11-12: el parte debe seguir «Recibido» y no estar abierto por otro especialista. */
    public Apertura abrir(int idParte) throws ErrorSistema {
        try {
            Parte p = ParteDAO.porId(idParte);
            if (!"Recibido".equals(p.estado())) {
                return new Apertura(p, null, p.estadoTexto());
            }
            Connection con = ReservaDAO.tomar(ReservaDAO.PARTE_EN_VERIFICACION, List.of(idParte)).conexion();
            if (con == null) {
                return new Apertura(p, null, "Recibido, en verificación por otro especialista");
            }
            Reserva reserva = new Reserva(con);
            p = ParteDAO.porId(idParte);                     // pudo cambiar entre la lectura y la reserva
            if (!"Recibido".equals(p.estado())) {
                reserva.close();
                return new Apertura(p, null, p.estadoTexto());
            }
            return new Apertura(p, reserva, null);
        } catch (SQLException e) {
            throw error(2, e);
        }
    }

    /** Datos de 3.02 (dato – valor) y lista de adjuntos de 3.03. */
    public record Declarado(List<String[]> filas, List<Adjunto> adjuntos) {}

    /** Paso 13. */
    public Declarado declarado(Parte p) throws ErrorSistema {
        try {
            DetalleParte d = ParteDAO.detalle(p.id(), p.categoria());
            List<Renglon> renglones = ParteDAO.renglones(p.id());
            return new Declarado(ResumenParte.filas(p.categoria(), d, renglones), AdjuntoDAO.deParte(p.id()));
        } catch (SQLException e) {
            throw error(2, e);
        }
    }

    /** Paso 16: contenido de un adjunto para verlo. */
    public byte[] contenido(Adjunto a) throws ErrorSistema {
        try {
            return AdjuntoDAO.contenido(a.id());
        } catch (SQLException e) {
            throw error(2, e);
        }
    }

    // ------------------------------------------------------------------ PNT-02-02

    /**
     * Pasos 21-24: VR-01 (los 4 puntos marcados; null = sin marcar), VR-02 (observación de 20 a 500 si hay
     * un «No cumple»; si todo cumple, vacía o de 20 a 500) y VR-03 (resultado elegido y coherente).
     */
    public static Errores validar(Boolean[] puntos, String observaciones, Resultado resultado) {
        Errores e = new Errores();
        boolean noCumple = false;
        for (Boolean b : puntos) {
            if (b == null) e.agregar("3.04", Mensajes.texto("MSG-02-04"));
            else noCumple |= !b;
        }
        String obs = Formato.texto(observaciones);
        if ((noCumple || !obs.isEmpty()) && (obs.length() < 20 || obs.length() > 500)) {
            e.agregar("3.05", Mensajes.texto("MSG-02-05"));
        }
        if (resultado == null || (resultado == Resultado.VERIFICADO && noCumple)) {
            e.agregar("3.06", Mensajes.texto("MSG-02-06"));
        }
        return e;
    }

    /** Lo que quedó al verificar: la constancia, o el estado al que pasó el parte si otro lo cambió (CA-03). */
    public record Verificado(String constancia, byte[] pdf, String archivo, String estadoActual) {}

    /**
     * Pasos 33-36 en una transacción: revalida VR-05, guarda los puntos, la observación, quién y cuándo,
     * deja el parte «Verificado» (la base asigna el número CAC y anota el historial con la observación)
     * y guarda la constancia DOC-02-01.
     */
    public Verificado verificar(Parte p, String observaciones) throws ErrorSistema {
        String usuario = Sesion.usuario();
        String obs = Formato.texto(observaciones).isEmpty() ? null : Formato.texto(observaciones);
        try {
            return Conexion.transaccion(usuario, con -> {
                Conexion.fijar(con, "app.observaciones", obs);
                ParteDAO.Verificacion v = ParteDAO.verificar(con, p.id(), usuario, obs);
                if (v == null) {
                    return new Verificado(null, null, null, ParteDAO.porId(con, p.id()).estadoTexto());
                }
                byte[] pdf = ConstanciaVerificacion.generar(v.constancia(), p, PUNTOS, obs,
                        Sesion.nombre() + " (" + usuario + ")", v.en());
                String archivo = ConstanciaVerificacion.nombreArchivo(v.constancia());
                DocumentoDAO.insertarDeParte(con, "DOC-02-01", v.constancia(), p.id(), archivo, "PDF", pdf, usuario);
                return new Verificado(v.constancia(), pdf, archivo, null);
            });
        } catch (SQLException e) {
            throw error(1, e);
        }
    }

    static ErrorSistema error(int operacion, SQLException e) {
        return new ErrorSistema(String.format("E-02%02d", operacion), e);
    }
}
