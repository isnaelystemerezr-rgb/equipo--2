package alimentoanimal.entidad;

/** Un renglón posible de las tablas del parte: valor en la base (parte_renglon.concepto) y texto en pantalla. */
public record Concepto(String codigo, String nombre) {

    @Override
    public String toString() {
        return nombre;
    }
}
