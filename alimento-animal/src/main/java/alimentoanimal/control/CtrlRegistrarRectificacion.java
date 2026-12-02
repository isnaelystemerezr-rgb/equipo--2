package alimentoanimal.control;

import alimentoanimal.app.Sesion;
import alimentoanimal.datos.AdjuntoDAO;
import alimentoanimal.datos.Conexion;
import alimentoanimal.datos.DocumentoDAO;
import alimentoanimal.datos.ObjecionDAO;
import alimentoanimal.datos.ParametroDAO;
import alimentoanimal.documentos.AcuseRectificacion;
import alimentoanimal.entidad.Adjunto;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.Objecion;
import alimentoanimal.entidad.ParteObjetado;
import alimentoanimal.entidad.Rol;
import alimentoanimal.entidad.Senalamiento;
import alimentoanimal.entidad.TipoDocumento;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * CUS-04 Registrar rectificación recibida. Lista los partes con la rectificación pendiente: «Objetado» y,
 * por el cambio C11, también «Incumplimiento» (la rectificación tardía levanta la paralización de CUS-07).
 * Valida VR-01 a VR-03 y, en una transacción, guarda la rectificación, las correcciones, la planilla, deja el
 * parte «Recibido» y guarda el acuse DOC-04-01. Errores: E-0401 (registrar), E-0402 (lecturas).
 */
public class CtrlRegistrarRectificacion {

    public static final String TODOS = "Todos", EN_PLAZO = "En plazo", VENCIDA = "VENCIDA";

    private int maxAdjuntos = 5;
    private int maxMb = 10;

    /** Paso 2: solo el grupo Especialista (MSG-04-17). */
    public static boolean tienePermiso(String opcion) {
        return Autorizacion.tieneRol(Rol.ESPECIALISTA, opcion);
    }

    /** Paso 3: partes con la rectificación pendiente, por fecha límite. */
    public List<ParteObjetado> pendientes() throws ErrorSistema {
        try {
            Map<String, BigDecimal> p = ParametroDAO.vigentes(List.of("MAX_ADJUNTOS", "MAX_MB_ADJUNTO"));
            maxAdjuntos = p.getOrDefault("MAX_ADJUNTOS", BigDecimal.valueOf(5)).intValue();
            maxMb = p.getOrDefault("MAX_MB_ADJUNTO", BigDecimal.TEN).intValue();
            return ObjecionDAO.porRectificar();
        } catch (SQLException e) {
            throw new ErrorSistema("E-0402", e);
        }
    }

    public int maxAdjuntos() {
        return maxAdjuntos;
    }

    /** Paso 7: filtro «Estado del plazo»; los que ya tienen incumplimiento están vencidos. */
    public static List<ParteObjetado> filtrar(List<ParteObjetado> lista, String filtro) {
        List<ParteObjetado> r = new ArrayList<>();
        for (ParteObjetado x : lista) {
            boolean enPlazo = x.enPlazo() && !"Incumplimiento".equals(x.parte().estado());
            if (TODOS.equals(filtro) || (EN_PLAZO.equals(filtro) && enPlazo) || (VENCIDA.equals(filtro) && !enPlazo)) {
                r.add(x);
            }
        }
        return r;
    }

    /** Lo necesario para PNT-04-02, o el estado que impide rectificar (CA-07). */
    public record Apertura(ParteObjetado parte, List<Senalamiento> senalamientos, String estadoActual) {}

    /** Pasos 10-11: vuelve a leer el parte y su última objeción. */
    public Apertura abrir(ParteObjetado elegido) throws ErrorSistema {
        try {
            ParteObjetado x = ObjecionDAO.deObjecion(elegido.objecion().id());
            if (!pendiente(x.parte().estado(), x.objecion().estado())) {
                return new Apertura(x, List.of(), x.parte().estadoTexto());
            }
            return new Apertura(x, ObjecionDAO.senalamientos(x.objecion().id()), null);
        } catch (SQLException e) {
            throw new ErrorSistema("E-0402", e);
        }
    }

    /** VR-05 (ampliada por C11): el parte sigue «Objetado» o «Incumplimiento» con su objeción sin rectificar. */
    static boolean pendiente(String estadoParte, String estadoObjecion) {
        return ("Objetado".equals(estadoParte) && "Abierta".equals(estadoObjecion))
                || ("Incumplimiento".equals(estadoParte) && "Incumplida".equals(estadoObjecion));
    }

    /** Paso 18 (VR-03): cada archivo de la planilla rectificada (MSG-04-07, MSG-04-18). */
    public ReglasArchivo.Revisado revisarArchivo(List<Adjunto> actuales, TipoDocumento tipo, String nombre, byte[] contenido) {
        return ReglasArchivo.revisar(actuales, tipo, nombre, contenido, maxAdjuntos, maxMb, "MSG-04-07", "MSG-04-18");
    }

    /** Una fila de 2.04 tal como se escribió. */
    public record Correccion(Senalamiento senalamiento, String valor, boolean noAplica, String justificacion) {}

    /**
     * Pasos 20-21: VR-01 (2.02: dd/mm/aaaa hh:mm, no antes de la objeción ni después de ahora), medio (2.03),
     * VR-02 (2.04) y VR-03 (2.05: al menos un archivo).
     */
    public static Errores validar(Objecion o, String recepcion, String medio, List<Correccion> correcciones,
                                  List<Adjunto> archivos, LocalDateTime ahora) {
        Errores e = new Errores();
        LocalDateTime r = Formato.fechaHora(recepcion);
        if (r == null) {
            e.agregar("2.02", Mensajes.texto("MSG-04-03"));
        } else if (r.isBefore(o.emitida().withSecond(0).withNano(0)) || r.isAfter(ahora)) {
            e.agregar("2.02", Mensajes.texto("MSG-04-04", "fecha", Formato.fechaHora(o.emitida())));
        }
        if (medio == null || !Listas.MEDIOS_RECEPCION.contains(medio)) e.agregar("2.03", Mensajes.texto("MSG-04-05"));
        for (Correccion c : correcciones) {
            if (c.noAplica()) {
                int n = Formato.texto(c.justificacion()).length();
                if (n < 10 || n > 300) e.agregar("2.04", Mensajes.texto("MSG-04-09"));
            } else {
                int n = Formato.texto(c.valor()).length();
                if (n < 1 || n > 300) e.agregar("2.04", Mensajes.texto("MSG-04-08"));
            }
        }
        if (archivos.isEmpty()) e.agregar("2.05", Mensajes.texto("MSG-04-06"));
        return e;
    }

    /** VR-04: la recepción es posterior a la fecha límite vigente (no bloquea). */
    public static boolean fueraDePlazo(Objecion o, LocalDateTime recepcion) {
        return recepcion != null && recepcion.isAfter(o.fechaLimite());
    }

    /** El acuse generado, o el estado que impidió guardar (CA-07). */
    public record Registrada(String acuse, byte[] pdf, String archivo, String estadoActual) {}

    /**
     * Pasos 27 a 30 en una transacción: revalida VR-05 con las filas bloqueadas, guarda la recepción (la base
     * pone el número ARE), las correcciones y la planilla, deja el parte «Recibido» (el historial anota el
     * acuse) y guarda DOC-04-01.
     */
    public Registrada registrar(Apertura a, LocalDateTime recepcion, String medio, List<Correccion> correcciones,
                                List<Adjunto> archivos) throws ErrorSistema {
        String usuario = Sesion.usuario();
        int idObjecion = a.parte().objecion().id();
        int idParte = a.parte().parte().id();
        try {
            return Conexion.transaccion(usuario, con -> {
                ObjecionDAO.Estados e = ObjecionDAO.bloquear(con, idObjecion);
                if (!pendiente(e.parte(), e.objecion())) {
                    return new Registrada(null, null, null, ObjecionDAO.deObjecion(con, idObjecion).parte().estadoTexto());
                }
                String are = ObjecionDAO.rectificar(con, idObjecion, recepcion, medio, usuario);
                List<Senalamiento> guardadas = new ArrayList<>();
                for (Correccion c : correcciones) {
                    Senalamiento s = new Senalamiento(c.senalamiento().id(), c.senalamiento().seccion(),
                            c.senalamiento().descripcion(), c.noAplica() ? null : Formato.texto(c.valor()), c.noAplica(),
                            c.noAplica() ? Formato.texto(c.justificacion()) : null);
                    ObjecionDAO.corregir(con, idObjecion, s);
                    guardadas.add(s);
                }
                List<Adjunto> subidos = new ArrayList<>();
                for (Adjunto x : archivos) subidos.add(AdjuntoDAO.insertarDeObjecion(con, idObjecion, x, usuario));
                boolean fuera = fueraDePlazo(a.parte().objecion(), recepcion);
                Conexion.fijar(con, "app.observaciones", "Rectificación " + are + (fuera ? " (FUERA DE PLAZO)" : ""));
                ObjecionDAO.cambiarEstado(con, idParte, "Recibido");
                byte[] pdf = AcuseRectificacion.generar(are, a.parte().parte(), a.parte().objecion().numero(),
                        a.parte().objecion().fechaLimite(), recepcion, medio, guardadas, subidos,
                        Sesion.nombre() + " (" + usuario + ")", LocalDateTime.now());
                String archivo = AcuseRectificacion.nombreArchivo(are);
                DocumentoDAO.insertarDeParte(con, "DOC-04-01", are, idParte, archivo, "PDF", pdf, usuario);
                return new Registrada(are, pdf, archivo, null);
            });
        } catch (SQLException e) {
            throw new ErrorSistema("E-0401", e);
        }
    }
}
