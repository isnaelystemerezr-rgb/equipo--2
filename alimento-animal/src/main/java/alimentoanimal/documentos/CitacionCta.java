package alimentoanimal.documentos;

import alimentoanimal.entidad.Convocatoria;
import alimentoanimal.entidad.Informe;
import alimentoanimal.entidad.Listas;
import alimentoanimal.interfaz.comun.Formato;

import java.util.ArrayList;
import java.util.List;

/**
 * DOC-15-01 Citación al Consejo Técnico Asesor (CUS-15 paso 27), 1 página: 1 encabezado con número, 2 informe a
 * evaluar, 3 fecha, hora y lugar, 4 orden del día, 5 expertos convocados, 6 firma del Coordinador.
 */
public final class CitacionCta {

    private CitacionCta() {}

    public static byte[] pdf(Convocatoria c, Informe i) {
        Pdf p = new Pdf("Citación " + c.numero()).encabezado("Citación al Consejo Técnico Asesor",
                InformeProvincial.DELEGACION + " · N.º " + c.numero());
        p.seccion("Informe a evaluar");
        p.campo("Informe", i.numero() + " – Informe provincial de planificación " + i.periodo());
        p.campo("Fecha de elaboración", Formato.fecha(i.fechaElaboracion()));
        p.seccion("Sesión");
        p.campo("Fecha y hora", Formato.fechaHora(c.fechaHora()));
        p.campo("Lugar", c.lugar());
        p.seccion("Orden del día").parrafo(c.ordenDia(), false, 10);
        p.seccion("Expertos convocados");
        List<String[]> filas = new ArrayList<>();
        for (Convocatoria.Participante x : c.participantes()) {
            filas.add(new String[] {x.nombre(), Listas.texto(Listas.ESPECIALIDADES, x.especialidad()), x.institucion()});
        }
        p.tabla(new String[] {"Nombre", "Especialidad", "Institución"}, new float[] {180, 130, 190},
                new boolean[] {false, false, false}, filas);
        p.espacioVertical(30).parrafo("______________________________", false, 10)
                .parrafo("Coordinador del Programa Alimento Animal · registrada " + Formato.fechaHora(c.registradaEn()), false, 9);
        return p.bytes();
    }
}
