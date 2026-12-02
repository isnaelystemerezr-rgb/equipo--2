package alimentoanimal.documentos;

import alimentoanimal.entidad.Adjunto;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.Remision;
import alimentoanimal.interfaz.comun.Formato;

import java.util.List;

/**
 * DOC-19-01 Constancia de evaluación de organismo superior (CUS-19 paso 27): 1 encabezado con número, 2 informe
 * y remisión, 3 organismo, fecha y documento, 4 resultado, 5 observaciones, 6 documento del organismo anexo (hash).
 */
public final class ConstanciaEvaluacion {

    private ConstanciaEvaluacion() {}

    public static byte[] pdf(Remision r, List<Adjunto> archivos) {
        Pdf p = new Pdf("Evaluación " + r.numeroEvaluacion()).encabezado("Constancia de evaluación de organismo superior",
                InformeProvincial.DELEGACION + " · N.º " + r.numeroEvaluacion());
        p.seccion("Informe y remisión");
        p.campo("Informe", r.informeOficial());
        p.campo("Remisión", r.numero() + " del " + Formato.fecha(r.fecha()));
        p.seccion("Organismo evaluador");
        p.campo("Organismo", r.organismo().equals("OTRO") ? r.nombreOtro() : Listas.texto(Listas.ORGANISMOS, r.organismo()));
        p.campo("Fecha de evaluación", Formato.fecha(r.fechaEvaluacion()));
        p.campo("N.º del documento", r.numeroDocumento() == null ? "—" : r.numeroDocumento());
        p.seccion("Resultado");
        p.campo("Resultado", r.resultado());
        p.seccion("Observaciones");
        p.parrafo(r.observaciones() == null ? "—" : r.observaciones(), false, 10);
        p.seccion("Documento del organismo anexo");
        for (Adjunto a : archivos) p.campo(a.nombre(), "SHA-256 " + a.hash());
        return p.bytes();
    }
}
