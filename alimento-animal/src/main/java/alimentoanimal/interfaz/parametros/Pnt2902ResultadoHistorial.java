package alimentoanimal.interfaz.parametros;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlConsultarHistorial.Opcion;
import alimentoanimal.control.CtrlConsultarHistorial.Periodo;
import alimentoanimal.entidad.CambioHistorial;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Pantalla;
import alimentoanimal.interfaz.comun.Tabla;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

/** PNT-29-02 Resultado del historial (CUS-29), solo lectura: no ofrece editar ni borrar (VR-04). */
public class Pnt2902ResultadoHistorial extends Pantalla {

    private final JButton volver;

    Pnt2902ResultadoHistorial(VentanaPrincipal ventana, Pnt2901HistorialCambios filtros, Opcion o, Periodo p,
                              List<CambioHistorial> cambios) {
        super(ventana);
        JLabel aplicados = aviso("2.01");
        aplicados.setText("Parámetro: " + o.etiqueta() + " · Período: " + Formato.fecha(p.desde())
                + " a " + Formato.fecha(p.hasta()));

        Tabla tabla = new Tabla("Fecha y hora", "Parámetro", "Anterior", "Nuevo", "Vigente desde", "Usuario", "Motivo");
        tabla.setName("2.02");
        tabla.anchos(115, 170, 150, 150, 90, 100, 220);
        List<Object[]> filas = new ArrayList<>();
        for (CambioHistorial c : cambios) {
            filas.add(new Object[] {Formato.fechaHora(c.fechaHora()), c.parametro(), c.anterior(), c.nuevo(),
                    Formato.fecha(c.vigenteDesde()), c.usuario(), c.motivo()});
        }
        tabla.filas(filas);
        JLabel aviso = aviso("MSG-29-01");
        if (cambios.isEmpty()) {
            mostrarAviso(aviso, Mensajes.texto("MSG-29-01"), false);      // CA-01
        }

        volver = boton("2.03", "Volver", true);
        volver.addActionListener(e -> ventana.mostrar(filtros));         // paso 21: conserva los filtros
        JPanel centro = new JPanel(new BorderLayout(0, 6));
        centro.add(new JScrollPane(tabla), BorderLayout.CENTER);
        centro.add(aviso, BorderLayout.SOUTH);
        add(aplicados, BorderLayout.NORTH);
        add(centro, BorderLayout.CENTER);
        add(botonera(volver), BorderLayout.SOUTH);
    }

    @Override
    public String cus() {
        return "29";
    }

    @Override
    public String titulo() {
        return "Resultado del historial";
    }

    @Override
    public JButton botonPorDefecto() {
        return volver;
    }
}
