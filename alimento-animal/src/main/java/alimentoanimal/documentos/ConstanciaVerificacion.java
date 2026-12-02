package alimentoanimal.documentos;

import alimentoanimal.entidad.Parte;
import alimentoanimal.interfaz.comun.Formato;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * DOC-02-01 Constancia de verificación (C02.8 de la especificación): PDF de una página con seis datos y
 * solo los de la entidad del parte. Nombre: CAC-AAAA-NNNNNN.pdf. La especificación da la maqueta como
 * figura; los seis datos se tomaron de lo que guarda la verificación (ver TRAZABILIDAD.md).
 */
public final class ConstanciaVerificacion {

    private static final DateTimeFormatter MES_ANIO = DateTimeFormatter.ofPattern("MM/uuuu");

    private ConstanciaVerificacion() {}

    public static String nombreArchivo(String constancia) {
        return constancia + ".pdf";
    }

    /** @param puntos los 4 puntos de la lista de comprobación (todos «Cumple» para quedar Verificado) */
    public static byte[] generar(String constancia, Parte p, List<String> puntos, String observaciones,
                                 String verificadoPor, LocalDateTime verificadoEn) {
        Pdf pdf = new Pdf("Constancia " + constancia);
        pdf.encabezado("Programa Alimento Animal — Constancia de verificación de parte primario",          // 1
                "Delegación Provincial de la Agricultura · Pinar del Río");
        pdf.campo("N.º de constancia", constancia);                                                       // 2
        pdf.campo("Fecha de verificación", Formato.fecha(verificadoEn.toLocalDate()));

        pdf.seccion("Parte verificado");                                                                  // 3
        pdf.campo("N.º de registro", p.numero());
        pdf.campo("Entidad", p.codigoEntidad() + " – " + p.entidad() + " (" + p.tipoEntidad() + ")");
        pdf.campo("Categoría y período", p.categoria().nombre + " · " + MES_ANIO.format(p.periodo()));
        pdf.campo("Fecha de recepción", Formato.fecha(p.fechaRecepcion()));                               // 4
        pdf.campo("Indicador de plazo", p.fueraDePlazo() ? "FUERA DE PLAZO" : "En plazo");

        pdf.seccion("Lista de comprobación");                                                             // 5
        List<String[]> filas = new ArrayList<>();
        for (String punto : puntos) {
            filas.add(new String[] {punto, "Cumple"});
        }
        pdf.tabla(new String[] {"Punto", "Resultado"}, new float[] {8, 2}, null, filas);
        pdf.campo("Observaciones", observaciones == null ? "—" : observaciones);

        pdf.seccion("Verificación");                                                                      // 6
        pdf.campo("Verificado por", verificadoPor);
        pdf.campo("Fecha y hora", Formato.fechaHora(verificadoEn));
        pdf.espacioVertical(14);
        pdf.parrafo("El parte queda en estado «Verificado» y no podrá modificarse.", true, 10);
        return pdf.bytes();
    }
}
