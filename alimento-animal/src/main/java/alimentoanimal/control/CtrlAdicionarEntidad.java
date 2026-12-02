package alimentoanimal.control;

import alimentoanimal.app.Sesion;
import alimentoanimal.datos.EntidadDAO;
import alimentoanimal.entidad.EntidadProductiva;
import alimentoanimal.interfaz.comun.Mensajes;

import java.sql.SQLException;

/** CUS-21 Adicionar entidad productiva (especialización de CUS-20). */
public class CtrlAdicionarEntidad extends CtrlGestionarEntidades {

    /** Resultado del guardado: código asignado, o el error que vuelve al formulario. */
    public record Guardado(String codigo, Errores errores, boolean codigosAgotados) {}

    @Override
    protected String cus() {
        return "21";
    }

    /**
     * Paso 3: siguiente código EP-NNNNN libre (los códigos nunca se reutilizan). Devuelve null si ya se
     * asignaron todos (CA-05, VEN-21-05).
     */
    public String siguienteCodigo() throws ErrorSistema {
        try {
            long n = EntidadDAO.siguienteNumero();
            return n > ULTIMO_NUMERO ? null : String.format("EP-%05d", n);
        } catch (SQLException e) {
            throw error(2, e);
        }
    }

    /**
     * Pasos 18 a 22: vuelve a comprobar que queden códigos y la unicidad con los datos más recientes,
     * y guarda la entidad Activa. El código definitivo lo asigna la base: si otro usuario adicionó una
     * entidad entretanto, es el siguiente libre.
     */
    public Guardado guardar(EntidadProductiva d) throws ErrorSistema {
        if (siguienteCodigo() == null) {
            return new Guardado(null, null, true);
        }
        Errores e = validar(d, true);
        if (e.hay()) {
            return new Guardado(null, e, false);
        }
        try {
            return new Guardado(EntidadDAO.insertar(Sesion.usuario(), d), null, false);
        } catch (SQLException ex) {
            if ("23505".equals(ex.getSQLState())) {      // otro usuario creó la misma entidad en este instante
                Errores dup = new Errores();
                dup.agregar("2.02", Mensajes.texto(msg(7), "nombre", d.nombre(), "municipio", d.municipio(),
                        "código", String.valueOf(duplicada(d))));
                return new Guardado(null, dup, false);
            }
            throw error(1, ex);
        }
    }
}
