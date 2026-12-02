package alimentoanimal.control;

import alimentoanimal.app.Sesion;
import alimentoanimal.datos.EntidadDAO;
import alimentoanimal.entidad.EntidadProductiva;

import java.sql.SQLException;

/** CUS-25 Reactivar entidad productiva (especialización de CUS-20; inversa de CUS-24). */
public class CtrlReactivarEntidad extends CtrlGestionarEntidades {

    @Override
    protected String cus() {
        return "25";
    }

    /** VR-02: vuelve a leer el estado; true si la entidad sigue Inactiva. */
    public boolean sigueInactiva(EntidadProductiva e) throws ErrorSistema {
        try {
            EntidadProductiva actual = EntidadDAO.porId(e.id());
            return actual != null && !actual.activa();
        } catch (SQLException ex) {
            throw error(2, ex);
        }
    }

    /** VR-03: código de otra entidad Activa con el mismo nombre y municipio, o null. */
    public String activaConMismoNombre(EntidadProductiva e) throws ErrorSistema {
        try {
            return EntidadDAO.duplicada(e.nombre(), e.municipio(), e.id(), true);
        } catch (SQLException ex) {
            throw error(2, ex);
        }
    }

    /** Pasos 16-17: false si otro usuario ya la reactivó (CA-03). El código y los datos se conservan. */
    public boolean reactivar(EntidadProductiva e) throws ErrorSistema {
        try {
            return EntidadDAO.cambiarEstado(Sesion.usuario(), e.id(), false, true);
        } catch (SQLException ex) {
            throw error(1, ex);
        }
    }
}
