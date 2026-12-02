package alimentoanimal.control;

import alimentoanimal.app.Sesion;
import alimentoanimal.datos.EntidadDAO;
import alimentoanimal.datos.ParteDAO;
import alimentoanimal.entidad.EntidadProductiva;

import java.sql.SQLException;

/**
 * CUS-24 Desactivar entidad productiva (especialización de CUS-20). Sustituye a la eliminación:
 * el sistema no ofrece borrar entidades en ninguna pantalla (VR-05).
 */
public class CtrlDesactivarEntidad extends CtrlGestionarEntidades {

    @Override
    protected String cus() {
        return "24";
    }

    /** VR-02: vuelve a leer el estado; true si la entidad sigue Activa. */
    public boolean sigueActiva(EntidadProductiva e) throws ErrorSistema {
        try {
            EntidadProductiva actual = EntidadDAO.porId(e.id());
            return actual != null && actual.activa();
        } catch (SQLException ex) {
            throw error(2, ex);
        }
    }

    /** VR-03: partes en curso (Recibido + Objetado + En inspección). Se advierte, pero se permite desactivar. */
    public int partesEnCurso(EntidadProductiva e) throws ErrorSistema {
        try {
            return ParteDAO.enCurso(e.id());
        } catch (SQLException ex) {
            throw error(2, ex);
        }
    }

    /** Pasos 20-21: false si otro usuario ya la desactivó (CA-04). No toca ningún parte. */
    public boolean desactivar(EntidadProductiva e) throws ErrorSistema {
        try {
            return EntidadDAO.cambiarEstado(Sesion.usuario(), e.id(), true, false);
        } catch (SQLException ex) {
            throw error(1, ex);
        }
    }
}
