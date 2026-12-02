package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlRegistrarParte;
import alimentoanimal.entidad.Encabezado;
import alimentoanimal.interfaz.comun.CampoTexto;

/** PNT-01-04 Formulario: Siembras para pienso porcino (pasos 33 a 35). */
class Pnt0104SiembrasPorcino extends FormularioParte {

    Pnt0104SiembrasPorcino(VentanaPrincipal ventana, CtrlRegistrarParte ctrl, Encabezado h, Pnt0101DatosParte origen) {
        super(ventana, ctrl, h, origen);
        CampoTexto yuca = decimal("4.01", "Hectáreas sembradas de yuca");
        CampoTexto boniato = decimal("4.02", "Hectáreas sembradas de boniato");
        CampoTexto rendYuca = decimal("4.03", "Rendimiento estimado de yuca (tn/ha)");
        CampoTexto rendBoniato = decimal("4.04", "Rendimiento estimado de boniato (tn/ha)");
        CampoTexto precioYuca = decimal("4.05", "Precio o costo unitario de yuca (CUP/tn)");
        CampoTexto precioBoniato = decimal("4.06", "Precio o costo unitario de boniato (CUP/tn)");
        decimal("4.07", "Hectáreas contratadas con la Empresa Porcina");
        codigo("4.08", "N.º del contrato (si hay hectáreas contratadas)");
        decimal("4.09", "Residuos de cosecha aprovechables (tn)");
        alCambiar(yuca, () -> {                                               // paso 35
            habilitar(rendYuca, !esCero(yuca));
            habilitar(precioYuca, !esCero(yuca));
        });
        alCambiar(boniato, () -> {
            habilitar(rendBoniato, !esCero(boniato));
            habilitar(precioBoniato, !esCero(boniato));
        });
        terminar();
    }
}
