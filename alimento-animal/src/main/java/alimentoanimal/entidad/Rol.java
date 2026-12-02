package alimentoanimal.entidad;

/** Los dos roles del sistema. El rol sale únicamente del grupo del Directorio Activo (VR-04 de CUS-32/33). */
public enum Rol {
    ESPECIALISTA("Especialista", "32", "da.grupo.especialista"),
    COORDINADOR("Coordinador", "33", "da.grupo.coordinador");

    /** Nombre del rol tal como se muestra y se guarda en registro_acceso.acceso. */
    public final String nombre;
    /** Número del caso de uso de autenticación del rol: 32 o 33. */
    public final String cus;
    /** Clave de config.properties con el nombre del grupo del DA. */
    public final String claveGrupo;

    Rol(String nombre, String cus, String claveGrupo) {
        this.nombre = nombre;
        this.cus = cus;
        this.claveGrupo = claveGrupo;
    }
}
