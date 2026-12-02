package alimentoanimal.documentos;

import alimentoanimal.entidad.Adjunto;
import alimentoanimal.entidad.Convocatoria;
import alimentoanimal.entidad.Informe;
import alimentoanimal.entidad.Listas;
import alimentoanimal.interfaz.comun.Formato;

import java.util.ArrayList;
import java.util.List;

/**
 * DOC-16-01 Constancia de dictamen del CTA (CUS-16 paso 33): 1 encabezado con número, 2 convocatoria e informe,
 * 3 asistentes y quórum, 4 sentido y fundamentación, 5 observaciones y plazo, 6 acta firmada anexa (archivos y hash).
 */
public final class ConstanciaDictamen {

    private ConstanciaDictamen() {}

    public static byte[] pdf(Convocatoria d, Informe i, List<Adjunto> acta) {
        Pdf p = new Pdf("Dictamen " + d.numeroDictamen()).encabezado("Constancia de dictamen del CTA",
                InformeProvincial.DELEGACION + " · N.º " + d.numeroDictamen());
        p.seccion("Convocatoria e informe");
        p.campo("Convocatoria", d.numero() + " · sesión del " + Formato.fecha(d.fechaDictamen()));
        p.campo("Informe", (i.numero() == null ? "Borrador" : i.numero()) + " – Informe provincial " + i.periodo());
        p.seccion("Asistentes (quórum RN-15)");
        List<String[]> filas = new ArrayList<>();
        for (Convocatoria.Participante x : d.participantes()) {
            if (x.asistio()) {
                filas.add(new String[] {x.nombre(), Listas.texto(Listas.ESPECIALIDADES, x.especialidad()), x.firmo() ? "Sí" : "No"});
            }
        }
        p.tabla(new String[] {"Nombre", "Especialidad", "Firmó"}, new float[] {220, 180, 100}, new boolean[] {false, false, false}, filas);
        p.seccion("Dictamen");
        p.campo("Sentido", d.sentido());
        p.parrafo(d.fundamentacion(), false, 10);
        p.seccion("Observaciones y plazo");
        if (d.observaciones() != null) p.parrafo(d.observaciones(), false, 10);
        p.campo("Plazo", d.fueraDePlazo() ? "FUERA DE PLAZO" : "En plazo");
        if (d.justificacion() != null) p.campo("Justificación del retraso", d.justificacion());
        p.seccion("Acta firmada anexa");
        for (Adjunto a : acta) p.campo(a.nombre(), "SHA-256 " + a.hash());
        p.parrafo("Registrado por " + d.dictaminadaPor() + " el " + Formato.fechaHora(d.dictaminadaEn()), false, 9);
        return p.bytes();
    }
}
