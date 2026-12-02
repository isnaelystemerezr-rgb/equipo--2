package alimentoanimal.control;

import alimentoanimal.entidad.ParametroNormativo;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import java.util.List;

/** CUS-27 Consultar parámetros (especialización de CUS-26). Solo lectura. */
public class CtrlConsultarParametros extends CtrlGestionarParametros {

    @Override
    protected String cus() {
        return "27";
    }

    /** VR-01: la búsqueda admite hasta 50 caracteres (MSG-27-03, CA-03); null si es válida. */
    public String errorBusqueda(String buscar) {
        return Formato.texto(buscar).length() > 50 ? Mensajes.texto(msg(3)) : null;
    }

    /** Paso 18: vuelve a leer el parámetro elegido con su valor programado. */
    public ParametroNormativo releer(ParametroNormativo p) throws ErrorSistema {
        return leer().stream().filter(x -> x.clave().equals(p.clave())).findFirst().orElse(p);
    }

    /** Paso 20: los cinco parámetros de la matriz, para mostrarla junta. */
    public List<ParametroNormativo> matriz() throws ErrorSistema {
        return matriz(leer());
    }
}
