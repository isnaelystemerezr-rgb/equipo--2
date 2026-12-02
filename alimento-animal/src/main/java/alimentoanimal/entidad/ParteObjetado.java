package alimentoanimal.entidad;

/**
 * Un parte «Objetado» o en «Incumplimiento» con su última objeción (listas de CUS-04 y CUS-06).
 * {@code enPlazo} y {@code horasRetraso} se calculan con la hora del servidor al leer.
 */
public record ParteObjetado(Parte parte, Objecion objecion, boolean enPlazo, long horasRetraso) {

    /** «Estado del plazo» de PNT-04-01: En plazo, VENCIDA, o VENCIDA con el incumplimiento ya registrado. */
    public String estadoPlazo() {
        if ("Incumplimiento".equals(parte.estado())) return "VENCIDA · incumplimiento";
        return enPlazo ? "En plazo" : "VENCIDA";
    }
}
