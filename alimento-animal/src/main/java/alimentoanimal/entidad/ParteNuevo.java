package alimentoanimal.entidad;

import java.util.List;

/** Todo lo que se guarda en el paso 58 de CUS-01 (parte, detalle, renglones y adjuntos). */
public record ParteNuevo(Encabezado encabezado, DetalleParte detalle, List<Renglon> renglones,
                         List<Adjunto> adjuntos, String observaciones) {}
