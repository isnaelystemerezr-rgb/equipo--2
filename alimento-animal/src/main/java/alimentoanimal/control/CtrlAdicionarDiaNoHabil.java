package alimentoanimal.control;

import alimentoanimal.app.Sesion;
import alimentoanimal.datos.DiaNoHabilDAO;
import alimentoanimal.entidad.DiaNoHabil;
import alimentoanimal.entidad.PlazoAfectado;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

/**
 * CUS-30 Adicionar día no hábil (especialización de CUS-26). Al guardar, la base recalcula las fechas
 * límite de los partes con plazo abierto (RN-01) y el alta queda en el historial (v_historial_dia_no_habil).
 */
public class CtrlAdicionarDiaNoHabil extends CtrlGestionarParametros {

    /** Resultado del guardado (pasos 36 a 41). */
    public record Guardado(boolean calendarioModificado, int recalculados) {}

    @Override
    protected String cus() {
        return "30";
    }

    /** Años de la lista «Año consultado»: del actual −1 al actual +2 (VR-02). */
    public static List<Integer> anios() {
        int a = LocalDate.now().getYear();
        return List.of(a - 1, a, a + 1, a + 2);
    }

    public List<DiaNoHabil> dias(int anio) throws ErrorSistema {
        try {
            return DiaNoHabilDAO.delAnio(anio);
        } catch (SQLException e) {
            throw error(2, e);
        }
    }

    /** Paso 4: versión del calendario al abrir (VR-07). */
    public String version() throws ErrorSistema {
        try {
            return DiaNoHabilDAO.version();
        } catch (SQLException e) {
            throw error(2, e);
        }
    }

    /** Pasos 17 a 22: VR-01 a VR-04 sobre 1.03 (fecha) y 1.04 (descripción). */
    public Errores validar(String fecha, String descripcion) throws ErrorSistema {
        Errores e = new Errores();
        String desc = Formato.texto(descripcion);
        if (Formato.texto(fecha).isEmpty()) {
            e.agregar("1.03", Mensajes.texto(msg(1)));
        } else {
            LocalDate f = Formato.fecha(fecha);
            List<Integer> anios = anios();
            if (f == null) {
                e.agregar("1.03", Mensajes.texto(msg(2)));
            } else if (!anios.contains(f.getYear())) {
                e.agregar("1.03", Mensajes.texto(msg(3), "año actual − 1", anios.get(0), "año actual + 2", anios.get(3)));
            } else if (f.getDayOfWeek() == DayOfWeek.SATURDAY || f.getDayOfWeek() == DayOfWeek.SUNDAY) {
                e.agregar("1.03", Mensajes.texto(msg(4), "fecha", Formato.fecha(f)));          // CA-03
            } else {
                try {
                    String registrado = DiaNoHabilDAO.vigenteEn(f);
                    if (registrado != null) {                                               // CA-04
                        e.agregar("1.03", Mensajes.texto(msg(5), "fecha", Formato.fecha(f), "descripción", registrado));
                    }
                } catch (SQLException ex) {
                    throw error(2, ex);
                }
            }
        }
        if (desc.isEmpty()) {
            e.agregar("1.04", Mensajes.texto(msg(1)));
        } else if (desc.length() < 3 || desc.length() > 100) {
            e.agregar("1.04", Mensajes.texto(msg(6)));                                      // CA-05
        }
        return e;
    }

    /** Pasos 24-25: partes cuya fecha límite cambiaría, sin guardar nada (VR-05). */
    public List<PlazoAfectado> plazosAfectados(String fecha, String descripcion) throws ErrorSistema {
        try {
            return DiaNoHabilDAO.agregar(Formato.fecha(fecha), Formato.texto(descripcion), Sesion.usuario(),
                    null, false).plazos();
        } catch (SQLException e) {
            throw error(2, e);
        }
    }

    /** Pasos 36 a 40 en una sola transacción; si otro usuario cambió el calendario no guarda (CA-08). */
    public Guardado guardar(String fecha, String descripcion, String version) throws ErrorSistema {
        try {
            DiaNoHabilDAO.Cambio c = DiaNoHabilDAO.agregar(Formato.fecha(fecha), Formato.texto(descripcion),
                    Sesion.usuario(), version, true);
            return new Guardado(!c.aplicado(), c.plazos().size());
        } catch (SQLException e) {
            throw error(1, e);
        }
    }
}
