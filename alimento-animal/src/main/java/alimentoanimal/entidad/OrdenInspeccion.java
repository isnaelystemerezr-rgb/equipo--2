package alimentoanimal.entidad;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Una fila de orden_inspeccion con su parte: la orden de CUS-09 y, cuando existe, el acta de CUS-10 y su
 * ajuste de CUS-11. {@code motivo}, {@code estado} y los datos del acta van como los guarda la base; los
 * textos de pantalla salen de {@link Listas}.
 */
public record OrdenInspeccion(int id, String numero, Parte parte, String motivo, String justificacion,
                              LocalDate fechaProgramada, String lugar, String representante, String estado,
                              LocalDateTime emitida, String programadaPor, String numeroOrigen, String motivoCambio,
                              Acta acta) {

    /** Datos del acta (CUS-10); null mientras la orden no se realiza. */
    public record Acta(String numero, LocalDate fecha, String resultado, String representanteNombre,
                       String representanteCargo, String firma, String constancia, String numeroConstancia,
                       String estado, String registradaPor, LocalDateTime registradaEn) {

        public boolean seNego() {
            return "Se nego".equals(firma);
        }
    }

    /** Fecha de la orden: el día en que se emitió (CUS-10 VR-01, decisión de TRAZABILIDAD.md). */
    public LocalDate fechaOrden() {
        return emitida.toLocalDate();
    }

    /** Estado como se muestra: «Reprogramada» es «Anulada por reprogramación» (VR-08 de CUS-09). */
    public String estadoTexto() {
        return "Reprogramada".equals(estado) ? "Anulada por reprogramación" : estado;
    }
}
