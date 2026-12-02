package alimentoanimal.documentos;

import alimentoanimal.entidad.OrdenInspeccion;
import alimentoanimal.entidad.Parte;
import alimentoanimal.interfaz.comun.Formato;

/**
 * DOC-10-02 Constancia de negativa de firma (C10.8): PDF de una página con seis elementos (n.º de constancia y
 * fecha; acta y orden; parte y entidad; representante que se negó; constancia de oficio; Especialista). El
 * sistema solo genera el documento; su entrega es externa. Nombre: CNF-AAAA-NNNNNN.pdf.
 */
public final class ConstanciaNegativaFirma {

    private ConstanciaNegativaFirma() {}

    public static String nombreArchivo(String numero) {
        return numero + ".pdf";
    }

    public static byte[] generar(OrdenInspeccion o, String especialista) {
        Parte p = o.parte();
        OrdenInspeccion.Acta a = o.acta();
        Pdf pdf = new Pdf("Constancia " + a.numeroConstancia());
        pdf.encabezado("Programa Alimento Animal — Constancia de negativa de firma",
                "Delegación Provincial de la Agricultura · Pinar del Río");
        pdf.campo("N.º de constancia", a.numeroConstancia());                                              // 1
        pdf.campo("Fecha y hora", Formato.fechaHora(a.registradaEn()));
        pdf.seccion("Acta y orden");                                                                       // 2
        pdf.campo("Acta de inspección", a.numero() + " (" + Formato.fecha(a.fecha()) + ")");
        pdf.campo("Orden de inspección", o.numero());
        pdf.seccion("Parte y entidad");                                                                    // 3
        pdf.campo("Parte", p.numero() + " · " + p.categoria().nombre);
        pdf.campo("Entidad", p.codigoEntidad() + " – " + p.entidad());
        pdf.seccion("Representante que se negó a firmar");                                                 // 4
        pdf.campo("Nombre y cargo", a.representanteNombre() + " · " + a.representanteCargo());
        pdf.seccion("Constancia de oficio");                                                               // 5
        pdf.parrafo(a.constancia(), false, 10);
        pdf.seccion("Especialista");                                                                       // 6
        pdf.campo("Deja constancia", especialista);
        pdf.espacioVertical(24);
        pdf.parrafo("Firma: ________________________________", false, 10);
        return pdf.bytes();
    }
}
