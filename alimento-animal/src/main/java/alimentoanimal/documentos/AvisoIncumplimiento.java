package alimentoanimal.documentos;

import alimentoanimal.entidad.ParteObjetado;
import alimentoanimal.interfaz.comun.Formato;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DOC-07-01 Aviso de incumplimiento de rectificación (C07.8), dirigido a la Delegación Provincial: PDF de
 * una página con los seis datos de VR-04 (n.º de aviso; entidades y partes con su notificación; fechas
 * límite vencidas; consecuencia; observación; emisor y fecha). Un aviso por operación [C10].
 */
public final class AvisoIncumplimiento {

    private AvisoIncumplimiento() {}

    public static String nombreArchivo(String numero) {
        return numero + ".pdf";
    }

    public static byte[] generar(String numero, List<ParteObjetado> partes, String observacion, String emitidoPor,
                                 LocalDateTime emitido) {
        Pdf pdf = new Pdf("Aviso " + numero);
        pdf.encabezado("Programa Alimento Animal — Aviso de incumplimiento de rectificación",                // 1
                "A la Delegación Provincial de la Agricultura · Pinar del Río");
        pdf.campo("N.º de aviso", numero);
        pdf.seccion("Entidades y partes que no rectificaron");                                              // 2 y 3
        List<String[]> filas = new ArrayList<>();
        for (ParteObjetado x : partes) {
            filas.add(new String[] {x.parte().codigoEntidad() + " – " + x.parte().entidad(), x.parte().numero(),
                    x.objecion().numero(), Formato.fechaHora(x.objecion().fechaLimite())});
        }
        pdf.tabla(new String[] {"Entidad", "Parte", "Notificación", "Fecha límite vencida"}, new float[] {4, 2.4f, 2.4f, 2.2f},
                null, filas);
        pdf.seccion("Consecuencia");                                                                        // 4
        pdf.parrafo("Se paraliza la asignación de recursos a las entidades relacionadas hasta que se registre la "
                + "rectificación de su parte.", false, 10);
        pdf.seccion("Observación");                                                                         // 5
        pdf.parrafo(observacion, false, 10);
        pdf.seccion("Emisión");                                                                             // 6
        pdf.campo("Emitido por", emitidoPor);
        pdf.campo("Fecha y hora", Formato.fechaHora(emitido));
        return pdf.bytes();
    }
}
