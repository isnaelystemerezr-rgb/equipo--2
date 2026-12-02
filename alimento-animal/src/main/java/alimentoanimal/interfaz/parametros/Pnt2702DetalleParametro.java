package alimentoanimal.interfaz.parametros;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlGestionarParametros;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.ParametroNormativo;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Pantalla;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.util.List;

/**
 * PNT-27-02 Detalle del parámetro (CUS-27), en solo lectura. En la matriz de distribución muestra los cinco
 * porcentajes juntos y MSG-27-04 (estado 2). La base no guarda una «descripción de uso» del parámetro,
 * así que 2.01 muestra clave, nombre, grupo y unidad.
 */
public class Pnt2702DetalleParametro extends Pantalla {

    private final JButton volver;

    Pnt2702DetalleParametro(VentanaPrincipal ventana, Pnt2701ConsultarParametros lista, ParametroNormativo p,
                            List<ParametroNormativo> matriz) {
        super(ventana);
        Formulario f = new Formulario();
        String parametro = matriz == null ? p.clave() + " — " + p.nombre()
                : "Matriz de distribución (" + String.join(", ", Listas.MATRIZ) + ")";
        campo(f, "2.01", "Parámetro", parametro + " · Grupo: " + p.grupo() + " · Unidad: " + p.unidad());
        JLabel aviso = aviso("MSG-27-04");
        if (matriz != null) {                                             // paso 20
            campo(f, "2.02", "Valor vigente", CtrlGestionarParametros.porcentajes(
                    matriz.stream().map(ParametroNormativo::valor).toList()) + " %");
            mostrarAviso(aviso, Mensajes.texto("MSG-27-04"), false);
        } else {
            campo(f, "2.02", "Valor vigente", CtrlGestionarParametros.valor(p, p.valor()) + " " + p.unidad());
        }
        campo(f, "2.03", "Vigente desde", Formato.fecha(p.vigenteDesde()));
        campo(f, "2.04", "Valor programado", p.valorProgramado() == null ? "Ninguno"
                : CtrlGestionarParametros.valor(p, p.valorProgramado()) + " " + p.unidad()
                  + " desde " + Formato.fecha(p.programadoDesde()));

        volver = boton("2.05", "Volver", true);
        volver.addActionListener(e -> ventana.mostrar(lista));            // paso 23: conserva filtros y selección
        JPanel cuerpo = new JPanel(new BorderLayout(0, 8));
        cuerpo.add(f, BorderLayout.NORTH);
        cuerpo.add(aviso, BorderLayout.CENTER);
        add(cuerpo, BorderLayout.NORTH);
        add(botonera(volver), BorderLayout.SOUTH);
    }

    private static void campo(Formulario f, String id, String etiqueta, String valor) {
        JTextField t = new JTextField(valor);
        t.setEditable(false);
        f.agregar(id, etiqueta, t);
    }

    @Override
    public String cus() {
        return "27";
    }

    @Override
    public String titulo() {
        return "Detalle del parámetro";
    }

    @Override
    public JButton botonPorDefecto() {
        return volver;
    }
}
