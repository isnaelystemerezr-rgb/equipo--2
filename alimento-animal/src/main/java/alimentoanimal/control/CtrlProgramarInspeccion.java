package alimentoanimal.control;

import alimentoanimal.app.Sesion;
import alimentoanimal.datos.Conexion;
import alimentoanimal.datos.DiaNoHabilDAO;
import alimentoanimal.datos.DocumentoDAO;
import alimentoanimal.datos.EntidadDAO;
import alimentoanimal.datos.InspeccionDAO;
import alimentoanimal.datos.ObjecionDAO;
import alimentoanimal.datos.ParametroDAO;
import alimentoanimal.datos.ParteDAO;
import alimentoanimal.documentos.OrdenDeInspeccion;
import alimentoanimal.entidad.Concepto;
import alimentoanimal.entidad.EntidadProductiva;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.OrdenInspeccion;
import alimentoanimal.entidad.Parcela;
import alimentoanimal.entidad.Parte;
import alimentoanimal.entidad.Rol;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * CUS-09 Programar inspección técnica («extend» de CUS-02 con el resultado «Requiere inspección»): programa la
 * orden (PNT-09-01), la lista (PNT-09-02), la reprograma (PNT-09-03) o la anula. Al programar, el parte queda
 * «En inspeccion» y se guarda DOC-09-01; al anular vuelve a «Recibido». Errores: E-0901 (guardar), E-0902 (lecturas).
 */
public class CtrlProgramarInspeccion {

    public static final int MAX_PARCELAS = 20;

    /** Filtro 7.01 de PNT-09-02. */
    public static final String TODOS = "Todos", PROGRAMADA = "Programada", REALIZADA = "Realizada", ANULADA = "Anulada";

    private static final String PATRON_NOMBRE = "[A-Za-zÁÉÍÓÚáéíóúÑñ ]{3,80}";

    private int diasMax = 30;

    /** Paso 2 (CA-15): solo el grupo Especialista. */
    public static boolean tienePermiso(String opcion) {
        return Autorizacion.tieneRol(Rol.ESPECIALISTA, opcion);
    }

    public int diasMax() {
        return diasMax;
    }

    private void leerParametro() throws SQLException {
        diasMax = ParametroDAO.vigentes(List.of("DIAS_MAX_PROGRAMACION"))
                .getOrDefault("DIAS_MAX_PROGRAMACION", BigDecimal.valueOf(30)).intValue();
    }

    // ------------------------------------------------------------------ PNT-09-01

    /**
     * Lo que se necesita para abrir PNT-09-01: el estado si el parte ya no está «Recibido», la orden activa si
     * tiene una (VR-07), el lugar propuesto, las parcelas propuestas y la lista «Cultivo/uso».
     */
    public record Inicio(String estadoActual, String ordenActiva, String lugar, List<Parcela> parcelas,
                         List<Concepto> cultivos) {}

    /** Pasos 3 a 5. */
    public Inicio iniciar(Parte p) throws ErrorSistema {
        try {
            leerParametro();
            Parte actual = ParteDAO.porId(p.id());
            String estado = "Recibido".equals(actual.estado()) ? null : actual.estadoTexto();
            String activa = InspeccionDAO.activa(p.id());
            EntidadProductiva e = EntidadDAO.porId(p.idEntidad());
            String lugar = e.nombre() + ", " + e.municipio();          // la base no guarda la dirección de la entidad
            List<Parcela> parcelas = SuperficiesParte.propuestas(p.categoria(),
                    InspeccionDAO.superficies(p.id(), p.categoria()));
            return new Inicio(estado, activa, lugar, parcelas, SuperficiesParte.cultivos(p.categoria()));
        } catch (SQLException e) {
            throw new ErrorSistema("E-0902", e);
        }
    }

    /** Paso 9: formato dd/mm/aaaa al salir de 6.04 (MSG-09-03), o null si está bien o vacío. */
    public static String errorFormato(String fecha) {
        return Formato.texto(fecha).isEmpty() || Formato.fecha(fecha) != null ? null : Mensajes.texto("MSG-09-03");
    }

    /** VR-02: dd/mm/aaaa numérica, desde hoy hasta hoy + DIAS_MAX_PROGRAMACION; el mensaje o null. */
    public static String errorFecha(String texto, LocalDate hoy, int diasMax) {
        LocalDate f = Formato.fecha(texto);
        if (f == null) return Mensajes.texto("MSG-09-03");
        if (f.isBefore(hoy) || f.isAfter(hoy.plusDays(diasMax))) {
            return Mensajes.texto("MSG-09-04", "máx", diasMax, "fecha", Formato.fecha(hoy.plusDays(diasMax)));
        }
        return null;
    }

    /**
     * Pasos 17 a 22: VR-01 (6.02, 6.03), VR-02 (6.04), VR-04 (6.05), VR-05 (6.06) y VR-06 (6.07). Las parcelas
     * sin nombre no cuentan (filas en blanco).
     */
    public static Errores validar(Concepto motivo, String justificacion, String fecha, String lugar,
                                  List<Parcela> parcelas, String representante, LocalDate hoy, int diasMax) {
        Errores e = new Errores();
        if (motivo == null) e.agregar("6.02", Mensajes.texto("MSG-09-01"));
        int n = Formato.texto(justificacion).length();
        if (n < 50 || n > 500) e.agregar("6.03", Mensajes.texto("MSG-09-02", "n", n));
        String f = errorFecha(fecha, hoy, diasMax);
        if (f != null) e.agregar("6.04", f);
        int l = Formato.texto(lugar).length();
        if (l < 3 || l > 120) e.agregar("6.05", Mensajes.texto("MSG-09-06"));
        List<Parcela> filas = conNombre(parcelas);
        if (filas.isEmpty() || filas.size() > MAX_PARCELAS) e.agregar("6.06", Mensajes.texto("MSG-09-07"));
        Set<String> nombres = new HashSet<>();
        for (Parcela p : filas) {
            if (!nombres.add(Formato.clave(p.nombre()))) {
                e.agregar("6.06", Mensajes.texto("MSG-09-08", "nombre", Formato.texto(p.nombre())));
            }
        }
        if (!Formato.texto(representante).matches(PATRON_NOMBRE)) e.agregar("6.07", Mensajes.texto("MSG-09-09"));
        return e;
    }

    /** Las filas de 6.06 con nombre, con el nombre sin espacios sobrantes (máximo 60 caracteres). */
    static List<Parcela> conNombre(List<Parcela> parcelas) {
        List<Parcela> r = new ArrayList<>();
        for (Parcela p : parcelas) {
            String nombre = Formato.texto(p.nombre());
            if (!nombre.isEmpty()) r.add(Parcela.nueva(nombre.length() > 60 ? nombre.substring(0, 60) : nombre,
                    p.cultivo(), p.declarada() == null ? BigDecimal.ZERO : p.declarada()));
        }
        return r;
    }

    /** VR-03: sábado, domingo o día no hábil del calendario (CUS-30). */
    public boolean diaNoHabil(LocalDate f) throws ErrorSistema {
        if (f.getDayOfWeek() == DayOfWeek.SATURDAY || f.getDayOfWeek() == DayOfWeek.SUNDAY) return true;
        try {
            return DiaNoHabilDAO.vigenteEn(f) != null;
        } catch (SQLException e) {
            throw new ErrorSistema("E-0902", e);
        }
    }

    /** La orden guardada, o lo que impidió guardarla: el estado del parte o su orden activa (CA-08). */
    public record Programada(String numero, LocalDate fecha, byte[] pdf, String archivo, String estadoActual,
                             String ordenActiva) {}

    /** Pasos 30 a 34 en una transacción (VR-07 con el parte bloqueado). */
    public Programada programar(Parte p, Concepto motivo, String justificacion, LocalDate fecha, String lugar,
                                List<Parcela> parcelas, String representante) throws ErrorSistema {
        String usuario = Sesion.usuario();
        List<Parcela> filas = conNombre(parcelas);
        try {
            return Conexion.transaccion(usuario, con -> {
                String estado = ObjecionDAO.bloquearParte(con, p.id());
                if (!"Recibido".equals(estado)) {
                    return new Programada(null, null, null, null, ParteDAO.porId(con, p.id()).estadoTexto(), null);
                }
                String activa = InspeccionDAO.activa(con, p.id());
                if (activa != null) {
                    return new Programada(null, null, null, null, null, activa);
                }
                InspeccionDAO.Emitida o = InspeccionDAO.insertar(con, p.id(), motivo.codigo(), Formato.texto(justificacion),
                        fecha, Formato.texto(lugar), Formato.texto(representante), null, null, filas, usuario);
                Conexion.fijar(con, "app.observaciones", "Orden de inspección " + o.numero());
                ObjecionDAO.cambiarEstado(con, p.id(), "En inspeccion");
                return emitir(con, o.id(), usuario);
            });
        } catch (SQLException e) {
            throw new ErrorSistema("E-0901", e);
        }
    }

    /** Genera y guarda DOC-09-01 de la orden recién insertada. */
    private static Programada emitir(Connection con, int idOrden, String usuario) throws SQLException {
        OrdenInspeccion orden = InspeccionDAO.deOrden(con, idOrden);
        byte[] pdf = OrdenDeInspeccion.generar(orden, InspeccionDAO.parcelas(con, idOrden),
                Sesion.nombre() + " (" + usuario + ")");
        String archivo = OrdenDeInspeccion.nombreArchivo(orden.numero());
        DocumentoDAO.insertarDeOrden(con, "DOC-09-01", orden.numero(), idOrden, archivo, "PDF", pdf, usuario);
        return new Programada(orden.numero(), orden.fechaProgramada(), pdf, archivo, null, null);
    }

    // ------------------------------------------------------------------ PNT-09-02

    /** Paso 45: todas las órdenes por fecha programada; también lee DIAS_MAX_PROGRAMACION para PNT-09-03. */
    public List<OrdenInspeccion> ordenes() throws ErrorSistema {
        try {
            leerParametro();
            return InspeccionDAO.ordenes();
        } catch (SQLException e) {
            throw new ErrorSistema("E-0902", e);
        }
    }

    /** Filtro 7.01; «Anulada» incluye las anuladas por reprogramación. */
    public static List<OrdenInspeccion> filtrar(List<OrdenInspeccion> todas, String estado) {
        List<OrdenInspeccion> r = new ArrayList<>();
        for (OrdenInspeccion o : todas) {
            boolean incluir = switch (estado) {
                case PROGRAMADA -> o.estado().equals("Programada");
                case REALIZADA -> o.estado().equals("Realizada");
                case ANULADA -> o.estado().equals("Anulada") || o.estado().equals("Reprogramada");
                default -> true;
            };
            if (incluir) r.add(o);
        }
        return r;
    }

    /** Estado actual de la orden (paso 50: debe seguir «Programada» para reprogramarla o anularla). */
    public OrdenInspeccion releer(OrdenInspeccion o) throws ErrorSistema {
        try {
            return InspeccionDAO.deOrden(o.id());
        } catch (SQLException e) {
            throw new ErrorSistema("E-0902", e);
        }
    }

    // ------------------------------------------------------------------ PNT-09-03

    /** Paso 52 (VR-08): 8.02 posterior a la fecha anterior y con VR-02; 8.03 de 20 a 300 caracteres. */
    public static Errores validarReprogramacion(LocalDate anterior, String nueva, String motivo, LocalDate hoy,
                                                int diasMax) {
        Errores e = new Errores();
        LocalDate f = Formato.fecha(nueva);
        if (f == null) {
            e.agregar("8.02", Mensajes.texto("MSG-09-03"));
        } else if (!f.isAfter(anterior)) {
            e.agregar("8.02", Mensajes.texto("MSG-09-16", "fecha anterior", Formato.fecha(anterior)));
        } else {
            String r = errorFecha(nueva, hoy, diasMax);
            if (r != null) e.agregar("8.02", r);
        }
        int n = Formato.texto(motivo).length();
        if (n < 20 || n > 300) e.agregar("8.03", Mensajes.texto("MSG-09-17"));
        return e;
    }

    /** La orden nueva y la que reemplaza, o el estado que impidió reprogramar. */
    public record Reprogramada(String numero, String anterior, LocalDate fecha, byte[] pdf, String archivo,
                               String estadoActual) {}

    /**
     * Paso 54 en una transacción: la orden anterior pasa a «Reprogramada» (se muestra «Anulada por
     * reprogramación») y se genera una orden nueva con las mismas parcelas, la nueva fecha y el motivo del cambio.
     */
    public Reprogramada reprogramar(OrdenInspeccion o, LocalDate nueva, String motivo) throws ErrorSistema {
        String usuario = Sesion.usuario();
        try {
            return Conexion.transaccion(usuario, con -> {
                InspeccionDAO.Estados e = InspeccionDAO.bloquear(con, o.id());
                if (!"Programada".equals(e.orden())) {
                    return new Reprogramada(null, null, null, null, null, InspeccionDAO.deOrden(con, o.id()).estadoTexto());
                }
                List<Parcela> parcelas = InspeccionDAO.parcelas(con, o.id());
                InspeccionDAO.cambiarEstado(con, o.id(), "Reprogramada");
                InspeccionDAO.Emitida n = InspeccionDAO.insertar(con, o.parte().id(), o.motivo(), o.justificacion(), nueva,
                        o.lugar(), o.representante(), o.id(), Formato.texto(motivo), parcelas, usuario);
                Programada p = emitir(con, n.id(), usuario);
                return new Reprogramada(p.numero(), o.numero(), nueva, p.pdf(), p.archivo(), null);
            });
        } catch (SQLException e) {
            throw new ErrorSistema("E-0901", e);
        }
    }

    /** Paso 59 en una transacción: la orden queda «Anulada» y el parte vuelve a «Recibido»; null si se anuló. */
    public String anular(OrdenInspeccion o) throws ErrorSistema {
        String usuario = Sesion.usuario();
        try {
            return Conexion.transaccion(usuario, con -> {
                InspeccionDAO.Estados e = InspeccionDAO.bloquear(con, o.id());
                if (!"Programada".equals(e.orden())) {
                    return InspeccionDAO.deOrden(con, o.id()).estadoTexto();
                }
                InspeccionDAO.cambiarEstado(con, o.id(), "Anulada");
                Conexion.fijar(con, "app.observaciones", "Inspección " + o.numero() + " anulada");
                ObjecionDAO.cambiarEstado(con, o.parte().id(), "Recibido");
                return null;
            });
        } catch (SQLException e) {
            throw new ErrorSistema("E-0901", e);
        }
    }

    /** Texto del motivo de la inspección. */
    public static String motivo(OrdenInspeccion o) {
        return Listas.texto(Listas.MOTIVOS_INSPECCION, o.motivo());
    }
}
