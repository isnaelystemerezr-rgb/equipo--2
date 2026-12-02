package alimentoanimal.entidad;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Una fila de informe_provincial (CUS-14 a CUS-19). */
public record Informe(int id, String numero, int anioInicio, int anioMeta, BigDecimal normaVacuno, BigDecimal normaMenor,
                      BigDecimal ugmVacuno, BigDecimal ugmMenor, String justificacionMetas, String introduccion,
                      String analisis, String conclusiones, String omisiones, LocalDate fechaElaboracion, String estado,
                      String numeroOficial, LocalDate fechaOficial, String elaboradoPor) {

    public String periodo() {
        return anioInicio + "–" + anioMeta;
    }

    /**
     * Se puede editar en CUS-14 solo mientras es «Borrador». Los demás estados (Cerrado, Avalado, Remitido, Aprobado y
     * En ajuste) se abren en modo consulta: la especificación no describe cómo se reelabora un informe «En ajuste».
     */
    public boolean editable() {
        return estado.equals("Borrador");
    }
}
