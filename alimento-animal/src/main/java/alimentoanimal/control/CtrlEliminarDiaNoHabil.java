package alimentoanimal.control;

import alimentoanimal.app.Sesion;
import alimentoanimal.datos.DiaNoHabilDAO;
import alimentoanimal.entidad.DiaNoHabil;
import alimentoanimal.entidad.PlazoAfectado;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import java.sql.SQLException;
import java.util.List;

/**
 * CUS-31 Eliminar día no hábil (especialización de CUS-26). La eliminación es lógica: el día se marca
 * como eliminado con usuario, fecha y motivo, y la baja queda en el historial (VR-05).
 */
public class CtrlEliminarDiaNoHabil extends CtrlGestionarParametros {

    /** Resultado de la eliminación (pasos 34 a 40). */
    public record Eliminado(boolean yaEliminado, int recalculados) {}

    @Override
    protected String cus() {
        return "31";
    }

    public List<DiaNoHabil> dias(int anio) throws ErrorSistema {
        try {
            return DiaNoHabilDAO.delAnio(anio);
        } catch (SQLException e) {
            throw error(2, e);
        }
    }

    /** Pasos 17 a 19: VR-01 (día seleccionado, 1.02) y VR-02 (motivo de 20 a 200 caracteres, 1.03). */
    public Errores validar(DiaNoHabil seleccionado, String motivo) {
        Errores e = new Errores();
        if (seleccionado == null) {
            e.agregar("1.02", Mensajes.texto(msg(2)));
        }
        int n = Formato.texto(motivo).length();
        if (n == 0) {
            e.agregar("1.03", Mensajes.texto(msg(3)));
        } else if (n < 20 || n > 200) {
            e.agregar("1.03", Mensajes.texto(msg(4)));
        }
        return e;
    }

    /** VR-03: el día sigue registrado (otro usuario pudo eliminarlo). */
    public boolean sigueRegistrado(DiaNoHabil d) throws ErrorSistema {
        try {
            return DiaNoHabilDAO.sigueRegistrado(d.id());
        } catch (SQLException e) {
            throw error(2, e);
        }
    }

    /** Pasos 22-23: partes cuya fecha límite cambiaría, sin guardar nada (VR-04). */
    public List<PlazoAfectado> plazosAfectados(DiaNoHabil d, String motivo) throws ErrorSistema {
        try {
            return DiaNoHabilDAO.eliminar(d.id(), Formato.texto(motivo), Sesion.usuario(), false).plazos();
        } catch (SQLException e) {
            throw error(2, e);
        }
    }

    /** Pasos 34 a 39 en una sola transacción. */
    public Eliminado eliminar(DiaNoHabil d, String motivo) throws ErrorSistema {
        try {
            DiaNoHabilDAO.Cambio c = DiaNoHabilDAO.eliminar(d.id(), Formato.texto(motivo), Sesion.usuario(), true);
            return new Eliminado(!c.aplicado(), c.plazos().size());
        } catch (SQLException e) {
            throw error(1, e);
        }
    }
}
