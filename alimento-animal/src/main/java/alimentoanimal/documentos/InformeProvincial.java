package alimentoanimal.documentos;

import alimentoanimal.control.CtrlConvertirBalances;
import alimentoanimal.entidad.Balance;
import alimentoanimal.entidad.Informe;
import alimentoanimal.interfaz.comun.Formato;

import java.util.ArrayList;
import java.util.List;

/**
 * DOC-14-01 Informe provincial de planificación (DOCX y PDF) y DOC-14-02 Tablas de balances (XLSX), CUS-14 paso 64:
 * portada, introducción (5.01), Tablas 1 a 5, análisis y brechas (5.02 y 4.04), cobertura y omisiones (2.02 y 5.04),
 * conclusiones (5.03) y firmas del Coordinador y del aval del CTA.
 */
public final class InformeProvincial {

    public static final String DELEGACION = "Delegación Provincial de la Agricultura · Pinar del Río";
    static final String[] COLUMNAS = {"Indicador", "Promedio base", "Meta", "Diferencia", "% incremento"};
    static final boolean[] DERECHA = {false, true, true, true, true};

    private final Informe informe;
    private final CtrlConvertirBalances.Resultado resultado;
    private final List<String> cobertura;
    private final List<String[]> brechas;
    private final int partes;

    public InformeProvincial(Informe informe, CtrlConvertirBalances.Resultado resultado, List<String> cobertura,
                             List<String[]> brechas, int partes) {
        this.informe = informe;
        this.resultado = resultado;
        this.cobertura = cobertura;
        this.brechas = brechas;
        this.partes = partes;
    }

    String titulo() {
        return "Informe provincial de planificación " + informe.anioInicio() + "–" + informe.anioMeta();
    }

    /** Filas de una tabla con F-09: coma decimal, espacio de miles; plazas sin decimales. */
    static List<String[]> filas(Balance t) {
        List<String[]> f = new ArrayList<>();
        for (Balance.Indicador x : t.indicadores()) {
            int d = x.columna().equals("plazas") ? 0 : 2;
            f.add(new String[] {x.nombre(), Formato.miles(x.base(), d), Formato.miles(x.meta(), d),
                    Formato.miles(x.diferencia(), d), x.pct() == null ? "—" : Formato.miles(x.pct(), 1) + " %"});
        }
        return f;
    }

    public byte[] docx() {
        Docx d = new Docx().logotipo()
                .centrado("Ministerio de la Agricultura", true, 14)
                .centrado(DELEGACION, false, 12)
                .centrado(titulo(), true, 18)
                .centrado("N.º " + informe.numero() + " · Fecha de elaboración " + Formato.fecha(informe.fechaElaboracion()), false, 12)
                .centrado(partes + " partes primarios verificados incluidos", false, 11)
                .saltoDePagina()
                .titulo("1. Introducción").parrafo(informe.introduccion())
                .titulo("2. Balances técnicos");
        int[] anchos = {3400, 1500, 1500, 1500, 1300};
        for (Balance t : resultado.tablas()) {
            d.parrafo(t.nombre()).tabla(COLUMNAS, anchos, DERECHA, filas(t));
        }
        d.parrafo(resultado.normas());
        d.titulo("3. Análisis de los balances y brechas").parrafo(informe.analisis())
                .tabla(new String[] {"Categoría", "Alimento (tn)", "Hectáreas", "Valor (MM CUP)"}, new int[] {3700, 1800, 1800, 1900},
                        new boolean[] {false, true, true, true}, brechas);
        if (informe.justificacionMetas() != null) d.campo("Justificación de metas menores al promedio", informe.justificacionMetas());
        d.titulo("4. Cobertura y omisiones");
        d.parrafo(cobertura.isEmpty() ? "Todas las entidades activas tienen partes verificados en sus categorías."
                : "Entidades sin parte verificado: " + String.join("; ", cobertura) + ".");
        if (informe.omisiones() != null) d.parrafo(informe.omisiones());
        d.titulo("5. Conclusiones y recomendaciones").parrafo(informe.conclusiones())
                .firma("Coordinador del Programa Alimento Animal · " + informe.elaboradoPor())
                .firma("Aval del Consejo Técnico Asesor (CTA)");
        return d.bytes();
    }

    public byte[] pdf() {
        Pdf p = new Pdf(titulo()).encabezado(titulo(), DELEGACION + " · N.º " + informe.numero());
        p.campo("Fecha de elaboración", Formato.fecha(informe.fechaElaboracion()));
        p.campo("Partes incluidos", String.valueOf(partes));
        p.seccion("1. Introducción").parrafo(informe.introduccion(), false, 10);
        p.seccion("2. Balances técnicos");
        float[] anchos = {190, 80, 80, 80, 70};
        for (Balance t : resultado.tablas()) {
            p.parrafo(t.nombre(), true, 10).tabla(COLUMNAS, anchos, DERECHA, filas(t));
        }
        p.parrafo(resultado.normas(), false, 9);
        p.seccion("3. Análisis de los balances y brechas").parrafo(informe.analisis(), false, 10)
                .tabla(new String[] {"Categoría", "Alimento (tn)", "Hectáreas", "Valor (MM CUP)"}, new float[] {200, 100, 100, 100},
                        new boolean[] {false, true, true, true}, brechas);
        if (informe.justificacionMetas() != null) p.campo("Justificación de metas", informe.justificacionMetas());
        p.seccion("4. Cobertura y omisiones").parrafo(cobertura.isEmpty()
                ? "Todas las entidades activas tienen partes verificados en sus categorías."
                : "Entidades sin parte verificado: " + String.join("; ", cobertura) + ".", false, 10);
        if (informe.omisiones() != null) p.parrafo(informe.omisiones(), false, 10);
        p.seccion("5. Conclusiones y recomendaciones").parrafo(informe.conclusiones(), false, 10);
        p.espacioVertical(30).parrafo("______________________________          ______________________________", false, 10)
                .parrafo("Coordinador (" + informe.elaboradoPor() + ")                        Aval del CTA", false, 9);
        return p.bytes();
    }

    /** DOC-14-02: una hoja por tabla con las cifras y las fórmulas de diferencia y % (F-07). */
    public byte[] xlsx() {
        Xlsx x = new Xlsx();
        for (Balance t : resultado.tablas()) {
            List<Xlsx.Celda[]> filas = new ArrayList<>();
            filas.add(new Xlsx.Celda[] {Xlsx.Celda.texto("Indicador"), Xlsx.Celda.texto("Promedio base"),
                    Xlsx.Celda.texto("Meta " + informe.anioMeta()), Xlsx.Celda.texto("Diferencia"), Xlsx.Celda.texto("% incremento")});
            int r = 2;
            for (Balance.Indicador i : t.indicadores()) {
                boolean indice = t.numero() <= 2 || i.nombre().startsWith("Obreros");
                String pct = indice ? "IF(B" + r + "=0,\"—\",ROUND(C" + r + "/B" + r + "*100,1))"
                        : "IF(C" + r + "=0,\"—\",ROUND((C" + r + "-B" + r + ")/C" + r + "*100,1))";
                filas.add(new Xlsx.Celda[] {Xlsx.Celda.texto(i.nombre()), Xlsx.Celda.numero(i.base().doubleValue()),
                        Xlsx.Celda.numero(i.meta().doubleValue()), Xlsx.Celda.formula("C" + r + "-B" + r), Xlsx.Celda.formula(pct)});
                r++;
            }
            if (t.indicadores().isEmpty()) filas.add(new Xlsx.Celda[] {Xlsx.Celda.texto(t.estado())});
            x.hoja("Tabla " + t.numero(), filas);
        }
        return x.bytes();
    }
}
