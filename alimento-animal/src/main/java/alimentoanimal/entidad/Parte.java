package alimentoanimal.entidad;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;

/** Un parte primario ya registrado, como lo leen la lista y la verificación (CUS-02). */
public record Parte(
        int id,
        String numero,
        int idEntidad,
        String codigoEntidad,
        String entidad,
        String tipoEntidad,
        Categoria categoria,
        YearMonth periodo,
        LocalDate fechaRecepcion,
        String medio,
        String numeroPlanilla,
        LocalDate fechaLimite,
        String estado,
        String observaciones,
        String registradoPor,
        LocalDateTime registradoEn,
        int adjuntos) {

    public boolean fueraDePlazo() {
        return fechaRecepcion.isAfter(fechaLimite);
    }

    /** Estado como se muestra («En inspección» en lugar de «En inspeccion», que es como lo guarda la base). */
    public String estadoTexto() {
        return estado.equals("En inspeccion") ? "En inspección" : estado;
    }
}
