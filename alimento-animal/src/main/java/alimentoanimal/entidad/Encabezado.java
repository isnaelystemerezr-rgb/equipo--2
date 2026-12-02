package alimentoanimal.entidad;

import java.time.LocalDate;
import java.time.YearMonth;

/** Datos de PNT-01-01 que pasan como encabezado (H.01 a H.06) al formulario de la categoría. */
public record Encabezado(EntidadProductiva entidad, Categoria categoria, YearMonth periodo,
                         LocalDate fechaRecepcion, String medio, String numeroPlanilla, LocalDate fechaLimite) {

    /** V-02: fuera de plazo si la fecha de recepción es posterior a la fecha límite. */
    public boolean fueraDePlazo() {
        return fechaRecepcion.isAfter(fechaLimite);
    }
}
