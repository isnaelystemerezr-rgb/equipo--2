package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlRegistrarParte;
import alimentoanimal.entidad.Encabezado;
import alimentoanimal.entidad.Listas;

import javax.swing.JComboBox;

/** PNT-01-02 Formulario: Ganado vacuno (pasos 22 a 28). */
class Pnt0102GanadoVacuno extends FormularioParte {

    Pnt0102GanadoVacuno(VentanaPrincipal ventana, CtrlRegistrarParte ctrl, Encabezado h, Pnt0101DatosParte origen) {
        super(ventana, ctrl, h, origen);
        tabla("2.01", "Cabezas bovinas por categoría", Listas.CATEGORIAS_ANIMAL, "Categoría de animal",
                new String[] {"Cabezas"}, new boolean[] {false});
        tabla("2.02", "Superficie sembrada y rendimiento por cultivo", Listas.CULTIVOS_VACUNO, "Cultivo",
                new String[] {"Superficie (ha)", "Rendimiento estimado (tn/ha)"}, new boolean[] {true, true});
        decimal("2.03", "Producción de pastos (tn)");
        decimal("2.04", "Producción de forrajes (tn)");
        decimal("2.05", "Producción de plantas proteicas (tn)");
        decimal("2.06", "Producción de concentrados (tn)");
        JComboBox<String> cert = siNo("2.07", "Certificación de uso de suelo ganadero emitida por el MINAG");
        codigo("2.08", "N.º de la certificación");
        fecha("2.09", "Fecha de emisión de la certificación");
        cert.addActionListener(e -> {                                         // paso 28
            boolean si = "Sí".equals(cert.getSelectedItem());
            mostrarCampo("2.08", si);
            mostrarCampo("2.09", si);
        });
        mostrarCampo("2.08", false);
        mostrarCampo("2.09", false);
        terminar();
    }
}
