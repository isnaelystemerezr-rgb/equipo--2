package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlRegistrarParte;
import alimentoanimal.entidad.Concepto;
import alimentoanimal.entidad.Encabezado;
import alimentoanimal.entidad.Listas;
import alimentoanimal.interfaz.comun.CampoTexto;

import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Font;
import java.awt.GridLayout;

/** PNT-01-06 Formulario: Demanda de fuerza laboral (pasos 39 a 41). */
class Pnt0106FuerzaLaboral extends FormularioParte {

    Pnt0106FuerzaLaboral(VentanaPrincipal ventana, CtrlRegistrarParte ctrl, Encabezado h, Pnt0101DatosParte origen) {
        super(ventana, ctrl, h, origen);
        int n = Listas.NIVELES_LABORALES.size();
        CampoTexto[] base = new CampoTexto[n];
        CampoTexto[] plazas = new CampoTexto[n];
        CampoTexto[] especialidades = new CampoTexto[n];
        JPanel pBase = grupo(), pPlazas = grupo(), pEsp = new JPanel(new GridLayout(n, 2, 8, 4));
        for (int i = 0; i < n; i++) {
            Concepto nivel = Listas.NIVELES_LABORALES.get(i);
            base[i] = enGrupo("6.01/" + nivel.codigo(), CampoTexto.numero(5, false));
            plazas[i] = enGrupo("6.02/" + nivel.codigo(), CampoTexto.numero(5, false));
            especialidades[i] = enGrupo("6.03/" + nivel.codigo(), new CampoTexto("p. ej. Ing. Agrónomo; Veterinaria", 200));
            pEsp.add(new JLabel(nivel.nombre()));
            pEsp.add(especialidades[i]);
            especialidades[i].setEnabled(false);
        }
        for (Concepto nivel : Listas.NIVELES_LABORALES) {
            pBase.add(rotulo(nivel.nombre()));
            pPlazas.add(rotulo(nivel.nombre()));
        }
        for (int i = 0; i < n; i++) {
            pBase.add(base[i]);
            pPlazas.add(plazas[i]);
            CampoTexto p = plazas[i], e = especialidades[i];
            alCambiar(p, () -> habilitar(e, !p.getText().isBlank() && !esCero(p)));   // paso 41
        }
        form.agregar("6.01", "Plantilla laboral base por categoría", base[0], pBase);
        form.agregar("6.02", "Plazas solicitadas por nivel", plazas[0], pPlazas);
        form.agregar("6.03", "Especialidades requeridas (niveles con plazas)", especialidades[0], pEsp);
        decimal("6.04", "Incremento de hectáreas agrícolas");
        entero("6.05", "Incremento de instalaciones", 4);
        areaTexto("6.06", "Fundamentación del incremento (50 a 1 000 caracteres)", 1000);
        entero("6.07", "Graduados previstos – universitarios", 5);
        entero("6.08", "Graduados previstos – técnicos medios", 5);
        terminar();
    }

    private static JPanel grupo() {
        return new JPanel(new GridLayout(2, Listas.NIVELES_LABORALES.size(), 8, 2));
    }

    private static JLabel rotulo(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(l.getFont().deriveFont(Font.PLAIN, 11f));
        return l;
    }
}
