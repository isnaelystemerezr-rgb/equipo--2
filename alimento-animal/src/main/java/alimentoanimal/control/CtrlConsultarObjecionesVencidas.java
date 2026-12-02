package alimentoanimal.control;

import alimentoanimal.datos.EntidadDAO;
import alimentoanimal.entidad.EntidadProductiva;
import alimentoanimal.entidad.ParteObjetado;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import java.sql.SQLException;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * CUS-06 Consultar objeciones vencidas (especialización de CUS-05). Es una consulta: no modifica datos.
 * Comprueba la selección antes de pasar a CUS-07 o CUS-08 (VR-03 a VR-05). Errores: E-0601/0602.
 */
public class CtrlConsultarObjecionesVencidas extends CtrlControlarObjeciones {

    @Override
    protected String cus() {
        return "06";
    }

    /** Paso 6: entidades activas del filtro 1.01, ordenadas por nombre. */
    public List<EntidadProductiva> entidades() throws ErrorSistema {
        try {
            List<EntidadProductiva> r = new ArrayList<>();
            for (EntidadProductiva e : EntidadDAO.todas()) {
                if (e.activa()) r.add(e);
            }
            r.sort(Comparator.comparing(e -> Formato.clave(e.nombre())));
            return r;
        } catch (SQLException e) {
            throw error(1, e);
        }
    }

    /** VR-02: si se escribe, mm/aaaa con mes 01-12 y año de 4 cifras. */
    public static boolean periodoValido(String texto) {
        String t = Formato.texto(texto);
        return t.isEmpty() || t.matches("(0[1-9]|1[0-2])/[0-9]{4}");
    }

    /** Paso 10: filtra por entidad (0 = «Todas») y período del parte, conservando el orden por retraso. */
    public static List<ParteObjetado> filtrar(List<ParteObjetado> lista, int idEntidad, String periodo) {
        String t = Formato.texto(periodo);
        YearMonth p = t.isEmpty() ? null : YearMonth.of(Integer.parseInt(t.substring(3)), Integer.parseInt(t.substring(0, 2)));
        List<ParteObjetado> r = new ArrayList<>();
        for (ParteObjetado x : lista) {
            if (idEntidad != 0 && x.parte().idEntidad() != idEntidad) continue;
            if (p != null && !x.parte().periodo().equals(p)) continue;
            r.add(x);
        }
        return r;
    }

    /** Qué impide seguir con la acción elegida: su ventana (null = aviso en la pantalla), el mensaje y su texto. */
    public record Impedimento(String ven, String msg, String texto) {}

    /** Pasos 15-17: VR-03 (alguna fila) y VR-05 (cada parte sigue «Objetado»). */
    public Impedimento antesDeIncumplimiento(List<ParteObjetado> seleccion) throws ErrorSistema {
        if (seleccion.isEmpty()) {
            return new Impedimento(null, "MSG-06-02", Mensajes.texto("MSG-06-02"));
        }
        return vigentes(seleccion);
    }

    /** Pasos 18-22: VR-04 (una sola fila y sin prórroga previa) y VR-05. */
    public Impedimento antesDeProrroga(List<ParteObjetado> seleccion) throws ErrorSistema {
        if (seleccion.isEmpty()) {
            return new Impedimento(null, "MSG-06-02", Mensajes.texto("MSG-06-02"));
        }
        if (seleccion.size() > 1) {
            return new Impedimento("VEN-06-03", "MSG-06-03", Mensajes.texto("MSG-06-03"));
        }
        if (seleccion.get(0).objecion().prorroga()) {
            return new Impedimento("VEN-06-01", "MSG-06-06", Mensajes.texto("MSG-06-06", "número", seleccion.get(0).parte().numero()));
        }
        return vigentes(seleccion);
    }

    private Impedimento vigentes(List<ParteObjetado> seleccion) throws ErrorSistema {
        try {
            Cambio c = primerCambio(seleccion);
            return c == null ? null : new Impedimento("VEN-06-02", "MSG-06-05",
                    Mensajes.texto("MSG-06-05", "número", c.parte().parte().numero(), "estado", c.estado()));
        } catch (SQLException e) {
            throw error(1, e);
        }
    }
}
