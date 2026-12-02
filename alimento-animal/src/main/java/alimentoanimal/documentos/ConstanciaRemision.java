package alimentoanimal.documentos;

import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.Remision;
import alimentoanimal.interfaz.comun.Formato;

/**
 * DOC-18-01 Constancia de remisión (CUS-18 paso 27), 1 página: 1 encabezado con número, 2 informe oficial,
 * 3 destinatario, 4 fecha, medio y oficio, 5 nota de registro manual.
 */
public final class ConstanciaRemision {

    private ConstanciaRemision() {}

    public static byte[] pdf(Remision r) {
        Pdf p = new Pdf("Remisión " + r.numero()).encabezado("Constancia de remisión",
                InformeProvincial.DELEGACION + " · N.º " + r.numero());
        p.seccion("Informe oficial");
        p.campo("Informe", r.informeOficial() + " · generado el " + Formato.fecha(r.fechaOficial()));
        p.seccion("Destinatario");
        p.campo("Destinatario", r.organismo().equals("OTRO") ? r.nombreOtro() : Listas.texto(Listas.ORGANISMOS, r.organismo()));
        p.seccion("Remisión");
        p.campo("Fecha de remisión", Formato.fecha(r.fecha()));
        p.campo("Medio", Listas.texto(Listas.MEDIOS_REMISION, r.medio()) + (r.descripcionMedio() == null ? "" : " – " + r.descripcionMedio()));
        p.campo("N.º de oficio", r.oficio());
        p.seccion("Nota");
        p.parrafo("Registro manual: el envío se hizo fuera del sistema. Registrado el " + Formato.fechaHora(r.registradaEn()) + ".", false, 10);
        return p.bytes();
    }
}
