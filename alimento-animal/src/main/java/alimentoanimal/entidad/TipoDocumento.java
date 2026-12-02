package alimentoanimal.entidad;

/**
 * Tipos de documento adjunto (CHECK de adjunto.tipo) que suben CUS-01 (tabla «Documentos adjuntos por
 * categoría») y CUS-04 (planilla rectificada). Los demás tipos de la base son de otros casos de uso.
 */
public enum TipoDocumento {
    PLANILLA("Planilla de parte recibida"),
    CERT_USO_SUELO("Certificación de uso de suelo ganadero emitida por el MINAG"),
    CERT_RESERVA_SECA("Certificación del volumen de reserva seca (heno o ensilaje)"),
    CONTRATO_PORCINO("Contrato con la Empresa Porcina"),
    CERT_RIEGO("Certificación del sistema de riego operativo"),
    FUNDAMENTACION("Fundamentación de la expansión física de áreas e instalaciones"),
    /** CUS-04: la planilla que la entidad entrega corregida. */
    PLANILLA_RECTIFICADA("Planilla rectificada"),
    /** CUS-10: el acta firmada por el Especialista y el representante (RN-17). */
    ACTA_INSPECCION("Acta firmada"),
    /** CUS-16: el acta del dictamen firmada por los asistentes. */
    ACTA_CTA("Acta firmada del CTA"),
    /** CUS-19: el documento del organismo evaluador. */
    DOC_EVALUACION("Documento de evaluación");

    public final String nombre;

    TipoDocumento(String nombre) {
        this.nombre = nombre;
    }

    /** Tipos que se ofrecen en la lista del formulario de la categoría (paso 45). */
    public static TipoDocumento[] de(Categoria c) {
        return switch (c) {
            case VACUNO -> new TipoDocumento[] {PLANILLA, CERT_USO_SUELO};
            case MENOR -> new TipoDocumento[] {PLANILLA, CERT_RESERVA_SECA};
            case PORCINO -> new TipoDocumento[] {PLANILLA, CONTRATO_PORCINO};
            case AVICOLA -> new TipoDocumento[] {PLANILLA, CERT_RIEGO};
            case LABORAL -> new TipoDocumento[] {PLANILLA, FUNDAMENTACION};
        };
    }

    @Override
    public String toString() {
        return nombre;
    }
}
