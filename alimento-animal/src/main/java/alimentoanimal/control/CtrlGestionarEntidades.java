package alimentoanimal.control;

import alimentoanimal.datos.EntidadDAO;
import alimentoanimal.entidad.EntidadProductiva;
import alimentoanimal.entidad.Listas;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import java.sql.SQLException;
import java.util.List;

/**
 * CUS-20 Gestionar entidades productivas (caso de uso abstracto). No se ejecuta solo: fija lo que
 * heredan sus especializaciones CUS-21 a CUS-25 — el acceso solo para el Coordinador (VR-01),
 * las reglas comunes de los datos (VR-02 a VR-05) y la búsqueda en la lista de entidades.
 */
public abstract class CtrlGestionarEntidades {

    public static final String ESTADO_TODAS = "Todas";
    public static final String ESTADO_ACTIVAS = "Activas";
    public static final String ESTADO_INACTIVAS = "Inactivas";
    public static final String TIPO_TODOS = "Todos";

    /** Patrón del nombre (VR-05 de CUS-20, VR-02 de CUS-21 y CUS-23). */
    private static final String PATRON_NOMBRE = "^[A-Za-zÁÉÍÓÚáéíóúÑñ0-9 .,/()-]{3,100}$";
    private static final String PATRON_TELEFONO = "^\\+?[0-9]{6,15}$";
    private static final String PATRON_CORREO = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";
    /** El código tiene 5 cifras en la base (v1.1, cambio C4): EP-00001 a EP-99999. */
    static final long ULTIMO_NUMERO = 99_999;

    /** Número del caso de uso concreto (21 a 25): elige sus mensajes MSG-NN-xx. */
    protected abstract String cus();

    protected String msg(int n) {
        return String.format("MSG-%s-%02d", cus(), n);
    }

    protected ErrorSistema error(int operacion, SQLException e) {
        return new ErrorSistema(String.format("E-%s%02d", cus(), operacion), e);
    }

    /** VR-01: solo el grupo Coordinador accede (CA-01 / CA-07: la pantalla muestra VEN-NN-91). */
    public static boolean tienePermiso(String opcion) {
        return Autorizacion.coordinador(opcion);
    }

    /** Todas las entidades, por código ascendente. La lista se filtra en memoria con {@link #filtrar}. */
    public List<EntidadProductiva> leer() throws ErrorSistema {
        try {
            return EntidadDAO.todas();
        } catch (SQLException e) {
            throw error(2, e);
        }
    }

    /**
     * Filtros de PNT-22-01, 23-01, 24-01 y 25-01: búsqueda desde 3 caracteres por coincidencia parcial
     * en código o nombre, sin distinguir mayúsculas ni tildes, combinada con «Y» con el estado y el tipo.
     */
    public static List<EntidadProductiva> filtrar(List<EntidadProductiva> todas, String buscar,
                                                  String estado, String tipo) {
        String b = Formato.clave(buscar);
        return todas.stream()
                .filter(e -> b.length() < 3 || Formato.clave(e.codigo()).contains(b)
                        || Formato.clave(e.nombre()).contains(b))
                .filter(e -> ESTADO_TODAS.equals(estado)
                        || (ESTADO_ACTIVAS.equals(estado) ? e.activa() : !e.activa()))
                .filter(e -> TIPO_TODOS.equals(tipo) || e.tipo().equals(tipo))
                .toList();
    }

    /** Datos del formulario ya recortados; teléfono y correo vacíos se guardan como null. */
    public static EntidadProductiva datos(EntidadProductiva base, String nombre, String tipo, String municipio,
                                          String telefono, String correo) {
        String t = Formato.texto(telefono);
        String c = Formato.texto(correo);
        return new EntidadProductiva(base == null ? 0 : base.id(), base == null ? null : base.codigo(),
                Formato.texto(nombre), tipo, municipio, t.isEmpty() ? null : t, c.isEmpty() ? null : c,
                base == null || base.activa(), base == null ? null : base.creadaEn(),
                base == null ? null : base.modificadaEn());
    }

    /**
     * VR-01 a VR-04 de CUS-21 y CUS-23, en ese orden: obligatorios, formato del nombre, unicidad de
     * nombre + municipio (si {@code conUnicidad}) y contacto. Campos 2.02 a 2.06.
     */
    public Errores validar(EntidadProductiva d, boolean conUnicidad) throws ErrorSistema {
        Errores e = new Errores();
        if (d.nombre().isEmpty()) {
            e.agregar("2.02", Mensajes.texto(msg(3)));
        } else if (!d.nombre().matches(PATRON_NOMBRE)) {
            e.agregar("2.02", Mensajes.texto(msg(4)));
        }
        if (d.tipo() == null || !Listas.TIPOS_ENTIDAD.contains(d.tipo())) {
            e.agregar("2.03", Mensajes.texto(msg(5)));
        }
        if (d.municipio() == null || !Listas.MUNICIPIOS.contains(d.municipio())) {
            e.agregar("2.04", Mensajes.texto(msg(6)));
        }
        if (conUnicidad && !e.tiene("2.02") && !e.tiene("2.04")) {
            String codigo = duplicada(d);
            if (codigo != null) {
                e.agregar("2.02", Mensajes.texto(msg(7), "nombre", d.nombre(), "municipio", d.municipio(),
                        "código", codigo));
            }
        }
        if (d.telefono() != null && !d.telefono().matches(PATRON_TELEFONO)) {
            e.agregar("2.05", Mensajes.texto(msg(8)));
        }
        if (d.correo() != null && (d.correo().length() > 80 || !d.correo().matches(PATRON_CORREO))) {
            e.agregar("2.06", Mensajes.texto(msg(9)));
        }
        return e;
    }

    /** Código de otra entidad con igual nombre y municipio, o null. */
    protected String duplicada(EntidadProductiva d) throws ErrorSistema {
        try {
            return EntidadDAO.duplicada(d.nombre(), d.municipio(), d.id(), false);
        } catch (SQLException ex) {
            throw error(2, ex);
        }
    }
}
