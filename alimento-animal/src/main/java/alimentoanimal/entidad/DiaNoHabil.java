package alimentoanimal.entidad;

import java.time.LocalDate;

/** Un día no hábil vigente (tabla dia_no_habil, sin marca de eliminado). */
public record DiaNoHabil(int id, LocalDate fecha, String descripcion) {
}
