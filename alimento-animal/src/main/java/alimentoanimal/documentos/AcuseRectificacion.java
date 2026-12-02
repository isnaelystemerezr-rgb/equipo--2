package alimentoanimal.documentos;

import alimentoanimal.entidad.Adjunto;
import alimentoanimal.entidad.Parte;
import alimentoanimal.entidad.Senalamiento;
import alimentoanimal.interfaz.comun.Formato;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DOC-04-01 Acuse de rectificación (C04.8): PDF de una página con seis datos (la maqueta es una figura;
 * los datos se tomaron de lo que guarda CUS-04, ver TRAZABILIDAD.md). Nombre: ARE-AAAA-NNNNNN.pdf.
 */
public final class AcuseRectificacion {

    private AcuseRectificacion() {}

    public static String nombreArchivo(String numero) {
        return numero + ".pdf";
    }

    public static byte[] generar(String numero, Parte p, String notificacion, LocalDateTime fechaLimite,
                                 LocalDateTime recepcion, String medio, List<Senalamiento> correcciones,
                                 List<Adjunto> archivos, String registradoPor, LocalDateTime registradoEn) {
        boolean fuera = recepcion.isAfter(fechaLimite);
        Pdf pdf = new Pdf("Acuse " + numero);
        pdf.encabezado("Programa Alimento Animal — Acuse de rectificación de parte primario",                // 1
                "Delegación Provincial de la Agricultura · Pinar del Río");
        pdf.campo("N.º de acuse", numero);                                                                 // 2
        pdf.campo("Fecha", Formato.fecha(registradoEn.toLocalDate()));
        pdf.seccion("Parte y objeción");                                                                   // 3
        pdf.campo("N.º de registro", p.numero());
        pdf.campo("Entidad", p.codigoEntidad() + " – " + p.entidad());
        pdf.campo("Notificación que responde", notificacion);
        pdf.seccion("Recepción de la planilla rectificada");                                               // 4
        pdf.campo("Fecha y hora", Formato.fechaHora(recepcion));
        pdf.campo("Medio", medio);
        pdf.campo("Fecha límite", Formato.fechaHora(fechaLimite));
        pdf.campo("Indicador de plazo", fuera ? "FUERA DE PLAZO" : "En plazo");
        pdf.seccion("Correcciones por señalamiento");                                                      // 5
        List<String[]> filas = new ArrayList<>();
        for (Senalamiento s : correcciones) {
            filas.add(new String[] {s.seccion(), s.noAplica() ? "No aplica: " + s.justificacion() : s.valorCorregido()});
        }
        pdf.tabla(new String[] {"Sección o campo", "Corrección"}, new float[] {3, 7}, null, filas);
        List<String[]> docs = new ArrayList<>();
        for (Adjunto a : archivos) {
            docs.add(new String[] {a.nombre(), ComprobanteRegistro.tamano(a.tamano()), a.hash().substring(0, 12)});
        }
        pdf.tabla(new String[] {"Planilla rectificada", "Tamaño", "Huella (SHA-256)"}, new float[] {6, 1.4f, 2.2f},
                new boolean[] {false, true, false}, docs);
        pdf.seccion("Registro");                                                                           // 6
        pdf.campo("Registrado por", registradoPor);
        pdf.campo("Fecha y hora", Formato.fechaHora(registradoEn));
        pdf.parrafo("El parte vuelve al estado «Recibido» para su verificación.", true, 10);
        return pdf.bytes();
    }
}
