package alimentoanimal.documentos;

import alimentoanimal.control.SuperficiesParte;
import alimentoanimal.entidad.Adjunto;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.OrdenInspeccion;
import alimentoanimal.entidad.Parcela;
import alimentoanimal.entidad.Parte;
import alimentoanimal.interfaz.comun.Formato;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * DOC-10-01 Acta de inspección en campo (C10.8): PDF de una o dos páginas con siete elementos (n.º de acta y
 * fecha; orden y parte; mediciones por parcela; resultado; representante y su firma; declaración del
 * Especialista; anexo). El acta firmada que se carga en 2.08 se guarda como adjunto de la orden y el
 * documento la cita como anexo, con su nombre y su huella. Nombre: AIC-AAAA-NNNNNN.pdf.
 */
public final class ActaDeInspeccion {

    private static final DateTimeFormatter MES_ANIO = DateTimeFormatter.ofPattern("MM/uuuu");

    private ActaDeInspeccion() {}

    public static String nombreArchivo(String numero) {
        return numero + ".pdf";
    }

    /** Dif. % de VR-05 con 2 decimales y coma; «n/a» si la declarada es 0. */
    public static String difPct(BigDecimal declarada, BigDecimal medida) {
        if (declarada.signum() == 0) return "n/a";
        return Formato.decimal(medida.subtract(declarada).multiply(BigDecimal.valueOf(100))
                .divide(declarada, 2, RoundingMode.HALF_UP), 2);
    }

    public static byte[] generar(OrdenInspeccion o, List<Parcela> parcelas, String especialista, Adjunto actaFirmada) {
        Parte p = o.parte();
        OrdenInspeccion.Acta a = o.acta();
        Pdf pdf = new Pdf("Acta " + a.numero());
        pdf.encabezado("Programa Alimento Animal — Acta de inspección en campo",
                "Delegación Provincial de la Agricultura · Pinar del Río");
        pdf.campo("N.º de acta", a.numero());                                                              // 1
        pdf.campo("Fecha de realización", Formato.fecha(a.fecha()));
        pdf.seccion("Orden y parte");                                                                      // 2
        pdf.campo("Orden de inspección", o.numero() + " (" + Formato.fecha(o.fechaOrden()) + ")");
        pdf.campo("Parte", p.numero() + " · " + p.categoria().nombre + " · " + MES_ANIO.format(p.periodo()));
        pdf.campo("Entidad", p.codigoEntidad() + " – " + p.entidad());
        pdf.campo("Lugar", o.lugar());
        pdf.seccion("Mediciones por parcela");                                                             // 3
        List<String[]> filas = new ArrayList<>();
        for (Parcela x : parcelas) {
            filas.add(new String[] {x.nombre(), SuperficiesParte.cultivo(p.categoria(), x.cultivo()).nombre(),
                    Formato.decimal(x.declarada(), 2), Formato.decimal(x.medida(), 2),
                    Formato.decimal(x.diferencia(), 2), difPct(x.declarada(), x.medida()),
                    Listas.texto(Listas.METODOS_MEDICION, x.metodo()), x.observacion() == null ? "" : x.observacion()});
        }
        pdf.tabla(new String[] {"Parcela", "Cultivo o uso", "Declarada (ha)", "Medida (ha)", "Dif. (ha)", "Dif. %",
                "Método", "Observación"}, new float[] {2, 1.6f, 1.7f, 1.4f, 1.2f, 1, 1.3f, 2.6f},
                new boolean[] {false, false, true, true, true, true, false, false}, filas);
        pdf.seccion("Resultado");                                                                          // 4
        pdf.parrafo(a.resultado() + (Listas.CON_AJUSTE.equals(a.resultado())
                ? ". El ajuste del parte se aplica después (CUS-11)." : "."), true, 10);
        pdf.seccion("Representante de la entidad");                                                        // 5
        pdf.campo("Nombre y cargo", a.representanteNombre() + " · " + a.representanteCargo());
        pdf.campo("Firma", Listas.texto(Listas.FIRMAS, a.firma())
                + (a.seNego() ? " (constancia " + a.numeroConstancia() + ")" : ""));
        pdf.seccion("Declaración del Especialista");                                                       // 6
        pdf.parrafo("Declaro haber realizado la inspección y firmar el acta.", false, 10);
        pdf.campo("Especialista", especialista);
        pdf.campo("Fecha y hora", Formato.fechaHora(a.registradaEn()));
        pdf.seccion("Anexo");                                                                              // 7
        if (actaFirmada != null) {
            pdf.campo("Acta firmada", actaFirmada.nombre() + " (" + actaFirmada.extension() + ", "
                    + Math.max(1, Math.round(actaFirmada.tamano() / 1024.0)) + " KB)");
            pdf.campo("Huella SHA-256", actaFirmada.hash());
        } else {
            pdf.parrafo("Sin acta firmada por el representante: ver la constancia de negativa de firma "
                    + a.numeroConstancia() + ".", false, 10);
        }
        return pdf.bytes();
    }
}
