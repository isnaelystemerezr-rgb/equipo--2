package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlRegistrarParte;
import alimentoanimal.entidad.Encabezado;
import alimentoanimal.interfaz.comun.CampoTexto;

import javax.swing.JComboBox;

/** PNT-01-05 Formulario: Siembras para pienso avícola (pasos 36 a 38). */
class Pnt0105SiembrasAvicola extends FormularioParte {

    Pnt0105SiembrasAvicola(VentanaPrincipal ventana, CtrlRegistrarParte ctrl, Encabezado h, Pnt0101DatosParte origen) {
        super(ventana, ctrl, h, origen);
        CampoTexto maiz = decimal("5.01", "Hectáreas sembradas de maíz");
        CampoTexto soya = decimal("5.02", "Hectáreas sembradas de soya");
        CampoTexto rendMaiz = decimal("5.03", "Rendimiento de grano seco de maíz (tn/ha)");
        CampoTexto rendSoya = decimal("5.04", "Rendimiento de grano seco de soya (tn/ha)");
        CampoTexto prodMaiz = decimal("5.05", "Producción de grano de maíz (tn)");
        CampoTexto prodSoya = decimal("5.06", "Producción de grano de soya (tn)");
        CampoTexto precioMaiz = decimal("5.07", "Precio o costo unitario de maíz (CUP/tn)");
        CampoTexto precioSoya = decimal("5.08", "Precio o costo unitario de soya (CUP/tn)");
        siNo("5.09", "Certificación de sistema de riego operativo");
        JComboBox<String> compromiso = siNo("5.10", "Compromiso de entrega a la planta territorial de pienso criollo");
        texto("5.11", "Nombre de la planta de pienso", 80);
        alCambiar(maiz, () -> {                                               // paso 38
            for (CampoTexto c : new CampoTexto[] {rendMaiz, prodMaiz, precioMaiz}) habilitar(c, !esCero(maiz));
        });
        alCambiar(soya, () -> {
            for (CampoTexto c : new CampoTexto[] {rendSoya, prodSoya, precioSoya}) habilitar(c, !esCero(soya));
        });
        compromiso.addActionListener(e -> mostrarCampo("5.11", "Sí".equals(compromiso.getSelectedItem())));
        mostrarCampo("5.11", false);
        terminar();
    }
}
