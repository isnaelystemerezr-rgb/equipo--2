package alimentoanimal.documentos;

import alimentoanimal.entidad.Parte;
import alimentoanimal.interfaz.comun.Formato;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * DOC-03-01 Notificación de objeción (C03.8): PDF vertical con ocho datos. La especificación da la maqueta
 * como figura; los ocho datos se tomaron de lo que guarda CUS-03 (ver TRAZABILIDAD.md). Nombre: NOB-AAAA-NNNNNN.pdf.
 */
public final class NotificacionObjecion {

    private static final DateTimeFormatter MES_ANIO = DateTimeFormatter.ofPattern("MM/uuuu");

    private NotificacionObjecion() {}

    public static String nombreArchivo(String numero) {
        return numero + ".pdf";
    }

    /** @param senalamientos pares sección – descripción */
    public static byte[] generar(String numero, int numeroDeObjecion, Parte p, List<String> motivos,
                                 List<String[]> senalamientos, String explicacion, LocalDateTime emitida,
                                 LocalDateTime fechaLimite, String emitidaPor) {
        Pdf pdf = new Pdf("Notificación " + numero);
        pdf.encabezado("Programa Alimento Animal — Notificación de objeción de parte primario",              // 1
                "Delegación Provincial de la Agricultura · Pinar del Río");
        pdf.campo("N.º de notificación", numero);                                                          // 2
        pdf.campo("Fecha y hora de emisión", Formato.fechaHora(emitida));
        if (numeroDeObjecion > 1) {
            pdf.campo("Objeción n.º", String.valueOf(numeroDeObjecion));
        }
        pdf.seccion("Parte objetado");                                                                     // 3
        pdf.campo("N.º de registro", p.numero());
        pdf.campo("Entidad", p.codigoEntidad() + " – " + p.entidad() + " (" + p.tipoEntidad() + ")");
        pdf.campo("Categoría y período", p.categoria().nombre + " · " + MES_ANIO.format(p.periodo()));
        pdf.campo("Fecha de recepción", Formato.fecha(p.fechaRecepcion()));
        pdf.seccion("Motivos de la objeción");                                                             // 4
        for (String m : motivos) {
            pdf.parrafo("• " + m, false, 10);
        }
        pdf.seccion("Señalamientos");                                                                      // 5
        List<String[]> filas = new ArrayList<>();
        for (int i = 0; i < senalamientos.size(); i++) {
            filas.add(new String[] {String.valueOf(i + 1), senalamientos.get(i)[0], senalamientos.get(i)[1]});
        }
        pdf.tabla(new String[] {"N.º", "Sección o campo", "Qué debe corregirse"}, new float[] {0.6f, 3, 7},
                new boolean[] {true, false, false}, filas);
        pdf.seccion("Explicación");                                                                        // 6
        pdf.parrafo(explicacion, false, 10);
        pdf.seccion("Plazo de rectificación");                                                             // 7
        pdf.campo("Fecha límite", Formato.fechaHora(fechaLimite));
        pdf.parrafo("La entidad debe entregar la planilla rectificada antes de esa fecha y hora. Si no lo hace, "
                + "se registrará el incumplimiento y se paralizará la asignación de recursos.", false, 10);
        pdf.seccion("Emisión");                                                                            // 8
        pdf.campo("Emitida por", emitidaPor);
        return pdf.bytes();
    }
}
