package alimentoanimal.entidad;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Datos propios de la categoría, uno por tabla de detalle de la base. Porcino y avícola comparten
 * detalle_pienso: cada uno llena sus columnas y deja las del otro en null (CHECK de la tabla).
 */
public sealed interface DetalleParte permits DetalleParte.Vacuno, DetalleParte.Menor,
        DetalleParte.Pienso, DetalleParte.Laboral {

    /** detalle_vacuno (2.03 a 2.09). */
    record Vacuno(BigDecimal prodPastos, BigDecimal prodForrajes, BigDecimal prodProteicas,
                  BigDecimal prodConcentrados, boolean certUsoSuelo, String numeroCertificacion,
                  LocalDate fechaEmisionCert) implements DetalleParte {}

    /** detalle_menor (3.02 a 3.07). */
    record Menor(BigDecimal haBancosProteina, BigDecimal haBancosForraje, BigDecimal tnBiomasa,
                 boolean usaBancosLocales, BigDecimal haBancosLocalesUsadas,
                 BigDecimal volumenHenoEnsilaje) implements DetalleParte {}

    /** detalle_pienso: porcino (4.07 a 4.09) o avícola (5.09 a 5.11). */
    record Pienso(BigDecimal haContratadas, String numeroContrato, BigDecimal residuosCosecha,
                  Boolean riegoCertificado, Boolean compromisoEntrega, String nombrePlanta) implements DetalleParte {}

    /** detalle_laboral (6.04 a 6.08). */
    record Laboral(BigDecimal incrementoHa, int incrementoInstalaciones, String fundamentacion,
                   int graduadosUniversitarios, int graduadosTecnicos) implements DetalleParte {}
}
