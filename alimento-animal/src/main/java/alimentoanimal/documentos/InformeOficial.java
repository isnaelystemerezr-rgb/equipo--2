package alimentoanimal.documentos;

import alimentoanimal.entidad.Balance;
import alimentoanimal.entidad.Convocatoria;
import alimentoanimal.entidad.Informe;
import alimentoanimal.interfaz.comun.Formato;

import java.util.List;

/**
 * DOC-17-01 Informe provincial de planificación (oficial), CUS-17 paso 19: 1 encabezado con logotipo y número IOF,
 * 2 resumen ejecutivo, 3 Tablas 1 a 5, 4 dictamen del CTA, 5 firma del Coordinador.
 */
public final class InformeOficial {

    private InformeOficial() {}

    public static byte[] pdf(Informe i, List<Balance> tablas, Convocatoria d) {
        Pdf p = new Pdf(i.numeroOficial()).encabezado("Informe provincial de planificación " + i.periodo(),
                InformeProvincial.DELEGACION + " · N.º " + i.numeroOficial());
        p.seccion("Resumen ejecutivo");
        p.campo("Informe", i.numero() + " · elaborado el " + Formato.fecha(i.fechaElaboracion()));
        p.campo("Fecha oficial", Formato.fecha(i.fechaOficial()));
        p.parrafo(i.conclusiones(), false, 10);
        p.seccion("Balances técnicos");
        float[] anchos = {190, 80, 80, 80, 70};
        for (Balance t : tablas) {
            p.parrafo(t.nombre(), true, 10).tabla(InformeProvincial.COLUMNAS, anchos, InformeProvincial.DERECHA,
                    InformeProvincial.filas(t));
        }
        p.seccion("Dictamen del Consejo Técnico Asesor");
        p.campo("Dictamen", d.numeroDictamen() + " · " + d.sentido() + " · " + Formato.fecha(d.fechaDictamen()));
        if (d.observaciones() != null) p.parrafo(d.observaciones(), false, 10);
        p.espacioVertical(30).parrafo("______________________________", false, 10)
                .parrafo("Coordinador del Programa Alimento Animal", false, 9);
        return p.bytes();
    }
}
