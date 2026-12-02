package alimentoanimal.entidad;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Una fila de informe_remision: la remisión del informe oficial (CUS-18) y su evaluación (CUS-19). */
public record Remision(int id, String numero, int idInforme, String informeOficial, LocalDate fechaOficial, String organismo,
                       String nombreOtro, LocalDate fecha, String medio, String descripcionMedio, String oficio,
                       LocalDateTime registradaEn, String numeroEvaluacion, LocalDate fechaEvaluacion,
                       String numeroDocumento, String resultado, String observaciones) {}
