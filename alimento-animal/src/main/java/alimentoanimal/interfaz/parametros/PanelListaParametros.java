package alimentoanimal.interfaz.parametros;

import alimentoanimal.control.CtrlGestionarParametros;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.ParametroNormativo;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Tabla;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Búsqueda y lista de parámetros, común a PNT-27-01 y PNT-28-01: «Buscar» (1.01), «Grupo» (1.02) y
 * la lista (1.03) con clave, nombre, valor vigente, unidad y vigente desde, ordenada por grupo y clave.
 */
public class PanelListaParametros extends JPanel {

    private final String cus;
    private final CampoTexto buscar;
    private final JComboBox<String> grupo = new JComboBox<>();
    private final Tabla tabla = new Tabla("Clave", "Parámetro", "Valor vigente", "Unidad", "Vigente desde");
    private final JLabel aviso = new JLabel(" ");
    private final Function<String, String> errorBusqueda;
    private List<ParametroNormativo> todos = List.of();
    private List<ParametroNormativo> visibles = new ArrayList<>();
    private Runnable alCambiar = () -> {};
    private final javax.swing.border.Border bordeBuscar;

    /**
     * @param errorBusqueda en CUS-27 la búsqueda de más de 50 caracteres se marca con MSG-27-03 y no filtra;
     *                      en CUS-28 el campo no admite más de 50 (null)
     */
    public PanelListaParametros(String cus, Function<String, String> errorBusqueda) {
        super(new BorderLayout(0, 6));
        this.cus = cus;
        this.errorBusqueda = errorBusqueda;
        this.buscar = new CampoTexto("clave o nombre", errorBusqueda == null ? 50 : 200);
        this.bordeBuscar = buscar.getBorder();
        grupo.addItem(CtrlGestionarParametros.GRUPO_TODOS);
        Listas.GRUPOS_PARAMETRO.forEach(grupo::addItem);
        buscar.setName("1.01");
        grupo.setName("1.02");
        tabla.setName("1.03");
        tabla.anchos(210, 260, 100, 90, 100);

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filtros.add(new JLabel("Buscar"));
        filtros.add(buscar);
        filtros.add(new JLabel("Grupo"));
        filtros.add(grupo);
        add(filtros, BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        aviso.setBorder(BorderFactory.createEmptyBorder(2, 2, 0, 0));
        add(aviso, BorderLayout.SOUTH);

        buscar.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { aplicarFiltros(); }
            public void removeUpdate(DocumentEvent e) { aplicarFiltros(); }
            public void changedUpdate(DocumentEvent e) { aplicarFiltros(); }
        });
        grupo.addActionListener(e -> aplicarFiltros());
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tabla.getSelectedRow() >= 0) {
                mostrarAviso(null, false);
            }
        });
    }

    public void alCambiar(Runnable r) {
        this.alCambiar = r;
    }

    public void cargar(List<ParametroNormativo> parametros) {
        this.todos = parametros;
        aplicarFiltros();
    }

    private void aplicarFiltros() {
        String error = errorBusqueda == null ? null : errorBusqueda.apply(buscar.getText());
        if (error != null) {                                              // CA-03 de CUS-27: no filtra
            buscar.setBorder(BorderFactory.createLineBorder(Formulario.ROJO, 2));
            mostrarAviso(error, true);
            return;
        }
        buscar.setBorder(bordeBuscar);
        ParametroNormativo marcado = seleccionado();
        visibles = new ArrayList<>(CtrlGestionarParametros.filtrar(todos, buscar.getText(),
                (String) grupo.getSelectedItem()));
        List<Object[]> filas = new ArrayList<>();
        for (ParametroNormativo p : visibles) {
            filas.add(new Object[] {p.clave(), p.nombre(), CtrlGestionarParametros.valor(p, p.valor()),
                    p.unidad(), Formato.fecha(p.vigenteDesde())});
        }
        tabla.filas(filas);
        if (todos.isEmpty()) {
            mostrarAviso("No hay parámetros.", false);
        } else {
            mostrarAviso(visibles.isEmpty() ? Mensajes.texto("MSG-" + cus + "-01") : null, false);
        }
        if (marcado != null) {
            seleccionar(marcado.clave());
        }
        alCambiar.run();
    }

    public boolean vacia() {
        return visibles.isEmpty();
    }

    public ParametroNormativo seleccionado() {
        int f = tabla.getSelectedRow();
        return f < 0 || f >= visibles.size() ? null : visibles.get(f);
    }

    public void seleccionar(String clave) {
        for (int i = 0; i < visibles.size(); i++) {
            if (visibles.get(i).clave().equals(clave)) {
                tabla.setRowSelectionInterval(i, i);
                tabla.scrollRectToVisible(tabla.getCellRect(i, 0, true));
                return;
            }
        }
    }

    public void avisarSinSeleccion() {
        mostrarAviso(Mensajes.texto("MSG-" + cus + "-02"), true);
    }

    private void mostrarAviso(String texto, boolean esError) {
        aviso.setText(texto == null ? " " : texto);
        aviso.setForeground(esError ? Formulario.ROJO : new Color(0x1F, 0x4E, 0x79));
    }
}
