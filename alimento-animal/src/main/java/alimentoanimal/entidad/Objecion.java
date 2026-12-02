package alimentoanimal.entidad;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Una objeción a un parte (tabla objecion) con lo que muestran las pantallas de CUS-04 a CUS-08.
 * {@code fechaLimite} es la vigente: la de la notificación o la de la prórroga, si se concedió.
 */
public record Objecion(
        int id,
        String numero,
        boolean[] motivos,
        String explicacion,
        LocalDateTime emitida,
        LocalDateTime fechaLimite,
        String estado,
        boolean prorroga,
        String numeroAviso) {

    /** Textos de los motivos marcados (dato 4 de DOC-03-01, 2.01 de PNT-04-02). */
    public List<String> motivosMarcados() {
        List<String> r = new ArrayList<>();
        for (int i = 0; i < motivos.length; i++) {
            if (motivos[i]) r.add(Listas.MOTIVOS_OBJECION.get(i));
        }
        return r;
    }
}
