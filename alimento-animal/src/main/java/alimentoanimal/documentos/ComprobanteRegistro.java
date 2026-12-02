package alimentoanimal.documentos;

import alimentoanimal.entidad.Adjunto;
import alimentoanimal.entidad.Encabezado;
import alimentoanimal.interfaz.comun.Formato;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * DOC-01-01 Comprobante de registro de parte primario (C01.8 de la especificación): PDF tamaño carta
 * con los 12 datos de su maqueta, en el mismo orden. Nombre: Comprobante_PAA-AAAA-NNNNNN.pdf.
 */
public final class ComprobanteRegistro {

    private static final DateTimeFormatter MES_ANIO = DateTimeFormatter.ofPattern("MM/uuuu");

    private ComprobanteRegistro() {}

    public static String nombreArchivo(String numero) {
        return "Comprobante_" + numero + ".pdf";
    }

    /**
     * @param resumen      filas «dato – valor» de la categoría (dato 8)
     * @param adjuntos     tal como quedaron guardados, con tamaño y huella (dato 9)
     * @param registradoPor nombre y usuario de quien registra (dato 11)
     */
    public static byte[] generar(String numero, Encabezado e, LocalDate fechaLimite, List<String[]> resumen,
                                 List<Adjunto> adjuntos, List<String> advertencias, String registradoPor,
                                 LocalDateTime registradoEn) {
        boolean fuera = e.fechaRecepcion().isAfter(fechaLimite);
        Pdf pdf = new Pdf("Comprobante " + numero);
        pdf.encabezado("Programa Alimento Animal — Comprobante de registro de parte primario",           // 1
                "Delegación Provincial de la Agricultura · Pinar del Río");
        pdf.campo("Número de registro", numero);                                                         // 2
        pdf.campo("Entidad", e.entidad().codigo() + " – " + e.entidad().nombre() + " (" + e.entidad().tipo() + ")"); // 3
        pdf.campo("Categoría y período", e.categoria().nombre + " · " + MES_ANIO.format(e.periodo()));  // 4
        pdf.campo("Fecha de recepción", Formato.fecha(e.fechaRecepcion()));                              // 5
        pdf.campo("Fecha límite de entrega", Formato.fecha(fechaLimite));
        pdf.campo("Indicador de plazo", fuera ? "FUERA DE PLAZO" : "En plazo");                          // 6
        pdf.campo("Medio de recepción", e.medio());                                                      // 7
        pdf.campo("N.º de planilla", e.numeroPlanilla() == null ? "—" : e.numeroPlanilla());

        pdf.seccion("Datos de la categoría");                                                            // 8
        pdf.tabla(new String[] {"Dato", "Valor"}, new float[] {5, 6}, null, resumen);

        pdf.seccion("Documentos adjuntos");                                                              // 9
        List<String[]> filas = new ArrayList<>();
        for (Adjunto a : adjuntos) {
            filas.add(new String[] {a.tipo().nombre, a.nombre(), tamano(a.tamano()), a.hash().substring(0, 12)});
        }
        pdf.tabla(new String[] {"Tipo", "Archivo", "Tamaño", "Huella (SHA-256)"}, new float[] {5, 4, 1.4f, 2.2f},
                new boolean[] {false, false, true, false}, filas);

        if (!advertencias.isEmpty()) {                                                                   // 10
            pdf.seccion("Advertencias aceptadas");
            for (String a : advertencias) {
                pdf.parrafo("• " + a, false, 10);
            }
        }

        pdf.seccion("Registro");                                                                         // 11
        pdf.campo("Registrado por", registradoPor);
        pdf.campo("Fecha y hora", Formato.fechaHora(registradoEn));
        pdf.espacioVertical(14);
        pdf.parrafo("Este comprobante acredita el registro del parte; no equivale a su verificación.", true, 10); // 12
        return pdf.bytes();
    }

    /** Tamaño legible: «850 KB», «2,4 MB». */
    static String tamano(long bytes) {
        if (bytes < 1024 * 1024) {
            return Math.max(1, Math.round(bytes / 1024.0)) + " KB";
        }
        return String.format("%.1f MB", bytes / (1024.0 * 1024)).replace('.', ',');
    }
}
