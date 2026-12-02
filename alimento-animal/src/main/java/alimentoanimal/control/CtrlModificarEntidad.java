package alimentoanimal.control;

import alimentoanimal.app.Sesion;
import alimentoanimal.datos.EntidadDAO;
import alimentoanimal.entidad.EntidadProductiva;

import java.sql.SQLException;

/** CUS-23 Modificar entidad productiva (especialización de CUS-20). Código y estado no se editan (VR-06). */
public class CtrlModificarEntidad extends CtrlGestionarEntidades {

    /** Cómo terminó el guardado (pasos 23 a 28). */
    public enum Resultado { GUARDADA, ERRORES, MODIFICADA_POR_OTRO }

    public record Guardado(Resultado resultado, Errores errores) {}

    @Override
    protected String cus() {
        return "23";
    }

    /** Paso 9: lee la entidad completa y su versión (fecha-hora de la última modificación, VR-05). */
    public EntidadProductiva cargar(int idEntidad) throws ErrorSistema {
        try {
            return EntidadDAO.porId(idEntidad);
        } catch (SQLException e) {
            throw error(2, e);
        }
    }

    /** Paso 18: ¿cambió algún campo entre 2.02 y 2.06? */
    public static boolean hayCambios(EntidadProductiva antes, EntidadProductiva ahora) {
        return !(antes.nombre().equals(ahora.nombre()) && antes.tipo().equals(ahora.tipo())
                && antes.municipio().equals(ahora.municipio())
                && java.util.Objects.equals(antes.telefono(), ahora.telefono())
                && java.util.Objects.equals(antes.correo(), ahora.correo()));
    }

    /**
     * Pasos 23 a 27: guarda solo si la versión de la entidad es la que se leyó al abrirla (VR-05); si
     * otro usuario la modificó, la desactivó o la reactivó entretanto, CA-08 (VEN-23-05). La unicidad se
     * comprueba de nuevo con los datos más recientes.
     */
    public Guardado guardar(EntidadProductiva antes, EntidadProductiva ahora) throws ErrorSistema {
        try {
            EntidadProductiva actual = EntidadDAO.porId(antes.id());
            if (actual == null || !java.util.Objects.equals(antes.modificadaEn(), actual.modificadaEn())) {
                return new Guardado(Resultado.MODIFICADA_POR_OTRO, null);
            }
            Errores e = validar(ahora, true);
            if (e.hay()) {
                return new Guardado(Resultado.ERRORES, e);
            }
            return EntidadDAO.actualizar(Sesion.usuario(), antes, ahora)
                    ? new Guardado(Resultado.GUARDADA, null)
                    : new Guardado(Resultado.MODIFICADA_POR_OTRO, null);
        } catch (SQLException ex) {
            throw error(1, ex);
        }
    }
}
