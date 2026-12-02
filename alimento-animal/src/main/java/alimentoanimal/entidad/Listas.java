package alimentoanimal.entidad;

import java.util.List;

/**
 * Listas fijas que ningún caso de uso edita. En la base son restricciones CHECK; aquí se usan para
 * llenar las listas desplegables en el orden de la especificación.
 */
public final class Listas {

    private Listas() {}

    /** VR-03 de CUS-20. */
    public static final List<String> TIPOS_ENTIDAD =
            List.of("Empresa", "UEB", "UBPC", "CPA", "CCS", "Productor individual");

    /** VR-04 de CUS-20: los 11 municipios de Pinar del Río, en el orden de la especificación. */
    public static final List<String> MUNICIPIOS = List.of("Pinar del Río", "Consolación del Sur", "Los Palacios",
            "San Luis", "San Juan y Martínez", "Guane", "Mantua", "Viñales", "Sandino", "La Palma",
            "Minas de Matahambre");

    /** Grupos de parámetros (CHECK de parametro_normativo.grupo), en el orden de PNT-27-01. */
    public static final List<String> GRUPOS_PARAMETRO = List.of("Consumo y equivalencias", "Rendimientos",
            "Precios (CUP)", "Matriz", "Plazos", "Metas 2030", "Calendario", "Sistema");

    /** Claves de la matriz de distribución en el orden 50-30-10-7-3 (CUS-28, VR-05). */
    public static final List<String> MATRIZ =
            List.of("MATRIZ_PASTOS", "MATRIZ_FORRAJES", "MATRIZ_PROTEICAS", "MATRIZ_RESIDUOS", "MATRIZ_PIENSOS");

    /** Parámetro de plazo cuyo cambio recalcula las fechas límite de los partes (CUS-28, paso 33). */
    public static final String PLAZO_ENTREGA = "DIAS_PLAZO_ENTREGA";

    // --- CUS-01: nomencladores de las tablas del parte (CHECK de parte_renglon.concepto) ---

    /** 2.01 «Categoría de animal». */
    public static final List<Concepto> CATEGORIAS_ANIMAL = List.of(new Concepto("VACA", "Vaca"),
            new Concepto("TORO", "Toro"), new Concepto("NOVILLA", "Novilla"), new Concepto("NOVILLO", "Novillo"),
            new Concepto("TERNERA", "Ternera"), new Concepto("TERNERO", "Ternero"), new Concepto("BUFALO", "Búfalo"));

    /** 2.02 «Cultivo». */
    public static final List<Concepto> CULTIVOS_VACUNO = List.of(new Concepto("PASTOS", "Pastos"),
            new Concepto("FORRAJES", "Forrajes"), new Concepto("PROTEICAS", "Plantas proteicas"),
            new Concepto("OTROS_CULTIVOS", "Otros"));

    /** 3.01 «Especie». */
    public static final List<Concepto> ESPECIES_MENOR = List.of(new Concepto("OVINO", "Ovino"),
            new Concepto("CAPRINO", "Caprino"), new Concepto("CUNICOLA", "Cunícola"),
            new Concepto("AVICOLA_ALT", "Avícola alternativo"));

    /** 6.01 a 6.03: niveles de la fuerza laboral. */
    public static final List<Concepto> NIVELES_LABORALES = List.of(new Concepto("UNIVERSITARIOS", "Universitarios"),
            new Concepto("TECNICOS", "Técnicos medios"), new Concepto("OBREROS_CALIF", "Obreros calificados"),
            new Concepto("OBREROS_AGRIC", "Obreros agrícolas"));

    /** Cultivos de las siembras para pienso (4.01-4.06 y 5.01-5.08). */
    public static final Concepto YUCA = new Concepto("YUCA", "Yuca");
    public static final Concepto BONIATO = new Concepto("BONIATO", "Boniato");
    public static final Concepto MAIZ = new Concepto("MAIZ", "Maíz");
    public static final Concepto SOYA = new Concepto("SOYA", "Soya");

    /** 1.05 «Medio de recepción». */
    public static final List<String> MEDIOS_RECEPCION = List.of("Papel", "Excel");

    // --- CUS-03: objeción ---

    /** 1.02 «Motivos de objeción», en el orden de las columnas motivo_* de objecion. */
    public static final List<String> MOTIVOS_OBJECION = List.of("Dato ilógico o fuera de rango",
            "Dato borroso o ilegible", "Error de cálculo", "Documento faltante o inválido");

    /** 1.03 «Sección o campo» de un señalamiento (seccion_parte); «Otro» es la única que se puede repetir. */
    public static final List<String> SECCIONES_PARTE = List.of("Identificación de la entidad", "Cifras de la planilla",
            "Totales declarados", "Documentos adjuntos", "Certificaciones y avales", "Otro");
    public static final String SECCION_OTRO = "Otro";

    // --- CUS-09 a CUS-11: inspección (CHECK de orden_inspeccion y parcela_inspeccion) ---

    /** 6.02 «Motivo de la inspección»: valor en la base y texto de la especificación. */
    public static final List<Concepto> MOTIVOS_INSPECCION = List.of(
            new Concepto("Duda sobre la existencia fisica", "Duda sobre la existencia física de las hectáreas"),
            new Concepto("Discrepancia planilla-documentos", "Discrepancia entre planilla y documentos"),
            new Concepto("Discrepancia grave en validacion", "Discrepancia grave detectada en CUS-12"),
            new Concepto("Otro", "Otro"));

    /** «Método» de 2.03 (CUS-10). */
    public static final List<Concepto> METODOS_MEDICION = List.of(new Concepto("GPS movil", "GPS móvil"),
            new Concepto("Cinta metrica", "Cinta métrica"), new Concepto("Otro", "Otro"));

    /** 2.07 «Firma del representante» (CUS-10). */
    public static final List<Concepto> FIRMAS = List.of(new Concepto("Firmo", "Firmó"),
            new Concepto("Se nego", "Se negó a firmar"));

    /** 2.04 «Resultado» del acta (CUS-10). */
    public static final String CONFORME = "Conforme", CON_AJUSTE = "Con ajuste";

    // --- CUS-15 a CUS-19 ---

    /** Especialidad de un experto del CTA (cta_participante.especialidad). */
    public static final List<Concepto> ESPECIALIDADES = List.of(new Concepto("Nutricion animal", "Nutrición animal"),
            new Concepto("Suelos", "Suelos"), new Concepto("Pastos y forrajes", "Pastos y forrajes"), new Concepto("Otra", "Otra"));

    /** 16.04 «Sentido del dictamen». */
    public static final List<String> SENTIDOS = List.of("Favorable", "Favorable con observaciones", "No favorable");

    /** 18.02 «Destinatario» y 19.02 «Organismo evaluador» (informe_remision.organismo). */
    public static final List<Concepto> ORGANISMOS = List.of(new Concepto("CAP", "Gobierno Provincial / CAP"),
            new Concepto("GEDEL", "GEDEL"), new Concepto("MINAG", "Delegación Provincial del MINAG"), new Concepto("OTRO", "Otro"));

    /** 18.05 «Medio» (informe_remision.medio). */
    public static final List<Concepto> MEDIOS_REMISION = List.of(new Concepto("Papel", "Papel"),
            new Concepto("Correo electronico", "Correo electrónico"), new Concepto("Otro", "Otro"));

    /** 19.05 «Resultado». */
    public static final List<String> RESULTADOS_EVALUACION = List.of("Aprobado", "Aprobado con observaciones", "No aprobado");

    /** Texto de un valor de la base en una de las listas anteriores (el mismo valor si no está). */
    public static String texto(List<Concepto> lista, String codigo) {
        for (Concepto c : lista) {
            if (c.codigo().equals(codigo)) return c.nombre();
        }
        return codigo;
    }

    /** Nombre de un concepto de cualquiera de las listas a partir de su código. */
    public static String nombreConcepto(String codigo) {
        for (List<Concepto> l : List.of(CATEGORIAS_ANIMAL, CULTIVOS_VACUNO, ESPECIES_MENOR, NIVELES_LABORALES,
                List.of(YUCA, BONIATO, MAIZ, SOYA))) {
            for (Concepto c : l) {
                if (c.codigo().equals(codigo)) {
                    return c.nombre();
                }
            }
        }
        return codigo;
    }
}
