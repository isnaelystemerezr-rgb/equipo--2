package alimentoanimal.control;

import alimentoanimal.datos.EntidadDAO;
import alimentoanimal.datos.ParteDAO;
import alimentoanimal.entidad.EntidadProductiva;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/** CUS-22 Consultar entidad productiva (especialización de CUS-20). Solo lectura. */
public class CtrlConsultarEntidad extends CtrlGestionarEntidades {

    /** Datos de PNT-22-02: la entidad, sus partes por estado (VR-04), el total y los «en curso». */
    public record Detalle(EntidadProductiva entidad, Map<String, Integer> partes, int total, int enCurso) {}

    @Override
    protected String cus() {
        return "22";
    }

    /** Pasos 12-13: lee la entidad y cuenta sus partes por estado. */
    public Detalle detalle(int idEntidad) throws ErrorSistema {
        try {
            EntidadProductiva e = EntidadDAO.porId(idEntidad);
            Map<String, Integer> conteo = ParteDAO.conteoPorEstado(idEntidad);
            Map<String, Integer> partes = new LinkedHashMap<>();
            partes.put("Recibido", conteo.getOrDefault("Recibido", 0));
            partes.put("Objetado", conteo.getOrDefault("Objetado", 0));
            partes.put("En inspección", conteo.getOrDefault("En inspeccion", 0));
            partes.put("Verificado", conteo.getOrDefault("Verificado", 0));
            int total = conteo.values().stream().mapToInt(Integer::intValue).sum();
            int enCurso = partes.get("Recibido") + partes.get("Objetado") + partes.get("En inspección");
            return new Detalle(e, partes, total, enCurso);
        } catch (SQLException ex) {
            throw error(1, ex);
        }
    }
}
