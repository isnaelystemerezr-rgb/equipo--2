package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlRegistrarParte;
import alimentoanimal.entidad.Encabezado;
import alimentoanimal.entidad.Listas;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import javax.swing.JComboBox;
import java.math.BigDecimal;

/** PNT-01-03 Formulario: Ganado menor (pasos 29 a 32). */
class Pnt0103GanadoMenor extends FormularioParte {

    private final CampoTexto proteina;
    private final CampoTexto usada;

    Pnt0103GanadoMenor(VentanaPrincipal ventana, CtrlRegistrarParte ctrl, Encabezado h, Pnt0101DatosParte origen) {
        super(ventana, ctrl, h, origen);
        tabla("3.01", "Cabezas por especie", Listas.ESPECIES_MENOR, "Especie", new String[] {"Cabezas"},
                new boolean[] {false});
        proteina = decimal("3.02", "Hectáreas de bancos de proteína");
        decimal("3.03", "Hectáreas de bancos de forraje");
        decimal("3.04", "Toneladas producidas de biomasa y forrajes");
        JComboBox<String> usa = siNo("3.05", "Uso de bancos de proteína locales de corte");
        usada = decimal("3.06", "Superficie de bancos de proteína locales usada (ha)");
        decimal("3.07", "Volumen certificado para heno o ensilaje (tn)");
        usa.addActionListener(e -> mostrarCampo("3.06", "Sí".equals(usa.getSelectedItem())));   // paso 31
        mostrarCampo("3.06", false);
        alCambiar(usada, this::revisarUsada);
        alCambiar(proteina, this::revisarUsada);
        terminar();
    }

    /** Paso 31: si 3.06 supera lo escrito en 3.02, lo marca en rojo con MSG-01-11. */
    private void revisarUsada() {
        BigDecimal u = Formato.decimal(usada.getText(), 2);
        BigDecimal p = Formato.decimal(proteina.getText(), 2);
        if (u != null && p != null && u.compareTo(p) > 0) {
            form.marcar("3.06", Mensajes.texto("MSG-01-11", "mín", "0,01", "máx", Formato.decimal(p, 2)));
        } else {
            form.limpiar("3.06");
        }
    }
}
