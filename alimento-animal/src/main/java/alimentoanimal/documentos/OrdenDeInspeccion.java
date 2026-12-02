package alimentoanimal.documentos;

import alimentoanimal.control.SuperficiesParte;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.OrdenInspeccion;
import alimentoanimal.entidad.Parcela;
import alimentoanimal.entidad.Parte;
import alimentoanimal.interfaz.comun.Formato;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * DOC-09-01 Orden de inspección técnica (C09.8): PDF de una página con los siete elementos de su maqueta (n.º de
 * orden; parte y entidad; motivo y justificación; fecha y lugar; parcelas a medir; representante; especialista y
 * espacio de firma) y el aviso de que las áreas se asientan en el acta. Nombre: IOI-AAAA-NNNNNN.pdf.
 */
public final class OrdenDeInspeccion {

    private static final DateTimeFormatter MES_ANIO = DateTimeFormatter.ofPattern("MM/uuuu");

    private OrdenDeInspeccion() {}

    public static String nombreArchivo(String numero) {
        return numero + ".pdf";
    }

    public static byte[] generar(OrdenInspeccion o, List<Parcela> parcelas, String especialista) {
        Parte p = o.parte();
        Pdf pdf = new Pdf("Orden " + o.numero());
        pdf.encabezado("Programa Alimento Animal — Orden de inspección técnica",
                "Delegación Provincial de la Agricultura · Pinar del Río");
        pdf.campo("N.º de orden", o.numero());                                                             // 1
        pdf.campo("Fecha de emisión", Formato.fechaHora(o.emitida()));
        if (o.numeroOrigen() != null) {
            pdf.campo("Reemplaza a", o.numeroOrigen() + " (reprogramada: " + o.motivoCambio() + ")");
        }
        pdf.seccion("Parte y entidad");                                                                    // 2
        pdf.campo("N.º de registro", p.numero());
        pdf.campo("Entidad", p.codigoEntidad() + " – " + p.entidad() + " (" + p.tipoEntidad() + ")");
        pdf.campo("Categoría y período", p.categoria().nombre + " · " + MES_ANIO.format(p.periodo()));
        pdf.seccion("Motivo y justificación");                                                             // 3
        pdf.campo("Motivo", Listas.texto(Listas.MOTIVOS_INSPECCION, o.motivo()));
        pdf.parrafo(o.justificacion(), false, 10);
        pdf.seccion("Fecha y lugar");                                                                      // 4
        pdf.campo("Fecha programada", Formato.fecha(o.fechaProgramada()));
        pdf.campo("Lugar o finca", o.lugar());
        pdf.seccion("Parcelas a medir");                                                                   // 5
        List<String[]> filas = new ArrayList<>();
        for (int i = 0; i < parcelas.size(); i++) {
            Parcela x = parcelas.get(i);
            filas.add(new String[] {String.valueOf(i + 1), x.nombre(), SuperficiesParte.cultivo(p.categoria(), x.cultivo()).nombre(),
                    x.declarada().signum() == 0 ? "—" : Formato.decimal(x.declarada(), 2)});
        }
        pdf.tabla(new String[] {"N.º", "Parcela", "Cultivo o uso", "Declarada (ha)"}, new float[] {0.6f, 4.4f, 3.4f, 2},
                new boolean[] {true, false, false, true}, filas);
        pdf.parrafo("Las áreas se medirán en campo y se asentarán en el acta (CUS-10).", true, 10);
        pdf.seccion("Representante que acompañará");                                                       // 6
        pdf.campo("Nombre", o.representante());
        pdf.seccion("Especialista");                                                                       // 7
        pdf.campo("Programada por", especialista);
        pdf.espacioVertical(24);
        pdf.parrafo("Firma: ________________________________", false, 10);
        return pdf.bytes();
    }
}
