package alimentoanimal.control;

import alimentoanimal.datos.ObjecionDAO;
import alimentoanimal.datos.ReservaDAO;
import alimentoanimal.entidad.ParteObjetado;
import alimentoanimal.entidad.Rol;
import alimentoanimal.interfaz.comun.Formato;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * CUS-05 Controlar objeciones vencidas: caso de uso abstracto (generalización) de CUS-06, CUS-07 y CUS-08.
 * Reúne sus reglas comunes: rol (VR-04), qué es una objeción vencida (VR-01), la observación de 20 a 500
 * caracteres (VR-02) y que el parte siga «Objetado» al abrir y al guardar (VR-03). No guarda datos.
 */
public abstract class CtrlControlarObjeciones {

    /** Estado que se informa cuando otro especialista tiene la objeción abierta en CUS-07 o CUS-08. */
    static final String EN_TRAMITE = "Objetado, en trámite por otro especialista";

    /** Código E-NNxx del caso de uso concreto (CUS-06, 07 u 08). */
    protected abstract String cus();

    protected ErrorSistema error(int operacion, SQLException e) {
        return new ErrorSistema(String.format("E-%s%02d", cus(), operacion), e);
    }

    /** VR-04 (CA-02 de CUS-05): solo el grupo Especialista del Directorio Activo. */
    public static boolean tienePermiso(String opcion) {
        return Autorizacion.tieneRol(Rol.ESPECIALISTA, opcion);
    }

    /** VR-01: «Objetado», fecha límite vencida según el servidor y sin incumplimiento; más retraso primero. */
    public List<ParteObjetado> vencidas() throws ErrorSistema {
        try {
            return ObjecionDAO.vencidas();
        } catch (SQLException e) {
            throw error(1, e);
        }
    }

    /** VR-02. */
    public static boolean observacionValida(String texto) {
        int n = Formato.texto(texto).length();
        return n >= 20 && n <= 500;
    }

    /** Un parte de la selección que ya no se puede tratar y su estado actual (VR-03). */
    public record Cambio(ParteObjetado parte, String estado) {}

    /** VR-03: el primer parte de la selección que ya no está «Objetado» con la objeción abierta, o null. */
    protected Cambio primerCambio(List<ParteObjetado> seleccion) throws SQLException {
        for (ParteObjetado x : seleccion) {
            ParteObjetado actual = ObjecionDAO.deObjecion(x.objecion().id());
            if (!"Objetado".equals(actual.parte().estado()) || !"Abierta".equals(actual.objecion().estado())) {
                return new Cambio(actual, actual.parte().estadoTexto());
            }
        }
        return null;
    }

    /** Lo que deja abrir PNT-07-01 o PNT-08-01: la reserva y los partes, o el cambio que lo impide. */
    public record Apertura(Reserva reserva, List<ParteObjetado> partes, Cambio cambio) {}

    /**
     * Paso 3-4 de CUS-07 y 4-5 de CUS-08: comprueba VR-03 y reserva las objeciones para el usuario mientras la
     * pantalla esté abierta. Si otro especialista ya las tiene abiertas, se informa como un cambio de estado.
     */
    protected Apertura abrirReservando(List<ParteObjetado> seleccion) throws ErrorSistema {
        try {
            Cambio c = primerCambio(seleccion);
            if (c != null) {
                return new Apertura(null, seleccion, c);
            }
            List<Integer> ids = new ArrayList<>();
            for (ParteObjetado x : seleccion) ids.add(x.objecion().id());
            ReservaDAO.Toma t = ReservaDAO.tomar(ReservaDAO.OBJECION_EN_TRAMITE, ids);
            if (t.conexion() == null) {
                ParteObjetado ocupado = seleccion.stream().filter(x -> x.objecion().id() == t.ocupado()).findFirst().orElseThrow();
                return new Apertura(null, seleccion, new Cambio(ocupado, EN_TRAMITE));
            }
            return new Apertura(new Reserva(t.conexion()), seleccion, null);
        } catch (SQLException e) {
            throw error(2, e);
        }
    }
}
