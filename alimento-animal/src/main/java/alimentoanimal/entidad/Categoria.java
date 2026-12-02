package alimentoanimal.entidad;

/**
 * Categoría del parte (lista 1.02 de PNT-01-01; CHECK de parte_primario.categoria). Cada una tiene su
 * formulario (PNT-01-02 a 06) y su tabla de detalle en la base.
 */
public enum Categoria {
    VACUNO("Ganado vacuno", "02"),
    MENOR("Ganado menor", "03"),
    PORCINO("Siembras para pienso porcino", "04"),
    AVICOLA("Siembras para pienso avícola", "05"),
    LABORAL("Demanda de fuerza laboral", "06");

    /** Texto que se muestra en pantalla y en los documentos. */
    public final String nombre;
    /** Número de su formulario: PNT-01-{pantalla}. */
    public final String pantalla;

    Categoria(String nombre, String pantalla) {
        this.nombre = nombre;
        this.pantalla = pantalla;
    }

    /** Valor que guarda la base (VACUNO, MENOR…). */
    public String codigo() {
        return name();
    }

    public static Categoria deCodigo(String codigo) {
        return valueOf(codigo);
    }

    @Override
    public String toString() {
        return nombre;
    }
}
