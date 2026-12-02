package alimentoanimal.entidad;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Una fila de cta_sesion: la convocatoria (CUS-15) y, si existe, su dictamen (CUS-16). */
public record Convocatoria(int id, String numero, int idInforme, String informe, LocalDateTime fechaHora, String lugar,
                           String ordenDia, String estado, String motivoAnulacion, LocalDateTime registradaEn,
                           String numeroDictamen, LocalDate fechaDictamen, String sentido, String fundamentacion,
                           String observaciones, boolean fueraDePlazo, String justificacion, String dictaminadaPor,
                           LocalDateTime dictaminadaEn, List<Participante> participantes) {

    /** Una fila de cta_participante: experto convocado (CUS-15) o asistente (CUS-16). {@code especialidad} como la base. */
    public record Participante(String nombre, String especialidad, String institucion, boolean asistio, boolean firmo) {}
}
