package alimentoanimal.interfaz.entidades;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlConsultarEntidad.Detalle;
import alimentoanimal.entidad.EntidadProductiva;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Pantalla;
import alimentoanimal.interfaz.comun.Tabla;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * PNT-22-02 Detalle de la entidad (CUS-22): datos de solo lectura (2.01), partes asociados por estado
 * (2.02) y «Volver a la lista» (2.03). Los 8 datos de 2.01 incluyen la fecha de alta (creada_en, [C7]).
 */
public class Pnt2202DetalleEntidad extends Pantalla {

    private final JButton volver;

    Pnt2202DetalleEntidad(VentanaPrincipal ventana, Pnt2201ConsultarEntidades lista, Detalle d) {
        super(ventana);
        EntidadProductiva e = d.entidad();
        Formulario datos = new Formulario();
        datos.setName("2.01");
        campo(datos, "Código", e.codigo());
        campo(datos, "Nombre", e.nombre());
        campo(datos, "Tipo", e.tipo());
        campo(datos, "Municipio", e.municipio());
        campo(datos, "Teléfono", e.telefono() == null ? "—" : e.telefono());
        campo(datos, "Correo", e.correo() == null ? "—" : e.correo());
        campo(datos, "Estado", e.estado());
        campo(datos, "Fecha de alta", Formato.fecha(e.creadaEn().toLocalDate()));

        Tabla partes = new Tabla("Estado", "Partes");
        partes.setName("2.02");
        List<Object[]> filas = new ArrayList<>();
        for (Map.Entry<String, Integer> f : d.partes().entrySet()) {
            filas.add(new Object[] {f.getKey(), f.getValue()});
        }
        partes.filas(filas);
        JScrollPane desplazable = new JScrollPane(partes);
        desplazable.setPreferredSize(new Dimension(320, 130));

        JLabel aviso = aviso("MSG-22-03");
        if (d.enCurso() > 0) {                                            // paso 17
            mostrarAviso(aviso, Mensajes.texto("MSG-22-03", "n", d.total(), "m", d.enCurso()), false);
        }

        volver = boton("2.03", "Volver a la lista", true);
        volver.addActionListener(ev -> ventana.mostrar(lista));          // conserva filtros y selección

        JPanel centro = new JPanel(new BorderLayout(0, 8));
        centro.add(new JLabel("Partes asociados"), BorderLayout.NORTH);
        centro.add(desplazable, BorderLayout.CENTER);
        centro.add(aviso, BorderLayout.SOUTH);
        JPanel cuerpo = new JPanel(new BorderLayout(0, 16));
        cuerpo.add(datos, BorderLayout.NORTH);
        cuerpo.add(centro, BorderLayout.WEST);
        add(cuerpo, BorderLayout.NORTH);
        add(botonera(volver), BorderLayout.SOUTH);
    }

    private static void campo(Formulario f, String etiqueta, String valor) {
        JTextField t = new JTextField(valor);
        t.setEditable(false);
        f.agregar(etiqueta, etiqueta, t);
    }

    @Override
    public String cus() {
        return "22";
    }

    @Override
    public String titulo() {
        return "Detalle de la entidad";
    }

    @Override
    public JButton botonPorDefecto() {
        return volver;
    }
}
