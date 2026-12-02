package alimentoanimal.interfaz.entidades;

import alimentoanimal.control.CtrlGestionarEntidades;
import alimentoanimal.entidad.EntidadProductiva;
import alimentoanimal.entidad.Listas;
import alimentoanimal.interfaz.comun.CampoTexto;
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

/**
 * Búsqueda y lista de entidades, común a PNT-22-01, PNT-23-01, PNT-24-01 y PNT-25-01:
 * «Buscar» (1.01), «Estado» (1.02), «Tipo» (1.03) y la lista (1.04) con código, nombre, tipo,
 * municipio y estado, ordenada por código. Sin resultados muestra MSG-NN-01 en pantalla;
 * sin selección, MSG-NN-02 sobre la lista.
 */
public class PanelListaEntidades extends JPanel {

    private final String cus;
    private final CampoTexto buscar = new CampoTexto("código o nombre", 50);
    private final JComboBox<String> estado = new JComboBox<>(new String[] {
            CtrlGestionarEntidades.ESTADO_TODAS, CtrlGestionarEntidades.ESTADO_ACTIVAS,
            CtrlGestionarEntidades.ESTADO_INACTIVAS});
    private final JComboBox<String> tipo = new JComboBox<>();
    private final Tabla tabla = new Tabla("Código", "Nombre", "Tipo", "Municipio", "Estado");
    private final JLabel aviso = new JLabel(" ");
    private final boolean primeraMarcada;
    private List<EntidadProductiva> todas = List.of();
    private List<EntidadProductiva> visibles = new ArrayList<>();
    private Runnable alCambiar = () -> {};

    /**
     * @param estadoInicial «Activas» o «Inactivas»
     * @param estadoFijo    en CUS-24 y CUS-25 la lista solo muestra entidades de ese estado
     * @param primeraMarcada en CUS-22 la primera fila aparece marcada por defecto
     */
    public PanelListaEntidades(String cus, String estadoInicial, boolean estadoFijo, boolean primeraMarcada) {
        super(new BorderLayout(0, 6));
        this.cus = cus;
        this.primeraMarcada = primeraMarcada;
        tipo.addItem(CtrlGestionarEntidades.TIPO_TODOS);
        Listas.TIPOS_ENTIDAD.forEach(tipo::addItem);
        estado.setSelectedItem(estadoInicial);
        estado.setEnabled(!estadoFijo);
        buscar.setName("1.01");
        estado.setName("1.02");
        tipo.setName("1.03");
        tabla.setName("1.04");
        tabla.anchos(80, 330, 140, 170, 80);

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filtros.add(new JLabel("Buscar"));
        filtros.add(buscar);
        filtros.add(new JLabel("Estado"));
        filtros.add(estado);
        filtros.add(new JLabel("Tipo"));
        filtros.add(tipo);
        add(filtros, BorderLayout.NORTH);
        JScrollPane desplazable = new JScrollPane(tabla);
        add(desplazable, BorderLayout.CENTER);
        aviso.setBorder(BorderFactory.createEmptyBorder(2, 2, 0, 0));
        add(aviso, BorderLayout.SOUTH);

        buscar.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { aplicarFiltros(); }
            public void removeUpdate(DocumentEvent e) { aplicarFiltros(); }
            public void changedUpdate(DocumentEvent e) { aplicarFiltros(); }
        });
        estado.addActionListener(e -> aplicarFiltros());
        tipo.addActionListener(e -> aplicarFiltros());
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tabla.getSelectedRow() >= 0) {
                mostrarAviso(null, false);
            }
        });
    }

    /** Se llama cuando cambia el contenido de la lista (la pantalla habilita o no su botón). */
    public void alCambiar(Runnable r) {
        this.alCambiar = r;
    }

    /** Carga la lista leída de la base y aplica los filtros escritos (se conservan). */
    public void cargar(List<EntidadProductiva> entidades) {
        this.todas = entidades;
        aplicarFiltros();
    }

    private void aplicarFiltros() {
        EntidadProductiva marcada = seleccionada();
        visibles = new ArrayList<>(CtrlGestionarEntidades.filtrar(todas, buscar.getText(),
                (String) estado.getSelectedItem(), (String) tipo.getSelectedItem()));
        List<Object[]> filas = new ArrayList<>();
        for (EntidadProductiva e : visibles) {
            filas.add(new Object[] {e.codigo(), e.nombre(), e.tipo(), e.municipio(), e.estado()});
        }
        tabla.filas(filas);
        mostrarAviso(visibles.isEmpty() ? Mensajes.texto("MSG-" + cus + "-01") : null, false);
        if (marcada != null) {
            seleccionar(marcada.id());
        } else if (primeraMarcada && !visibles.isEmpty()) {
            tabla.setRowSelectionInterval(0, 0);
        }
        alCambiar.run();
    }

    public boolean vacia() {
        return visibles.isEmpty();
    }

    public EntidadProductiva seleccionada() {
        int f = tabla.getSelectedRow();
        return f < 0 || f >= visibles.size() ? null : visibles.get(f);
    }

    public void seleccionar(int idEntidad) {
        for (int i = 0; i < visibles.size(); i++) {
            if (visibles.get(i).id() == idEntidad) {
                tabla.setRowSelectionInterval(i, i);
                tabla.scrollRectToVisible(tabla.getCellRect(i, 0, true));
                return;
            }
        }
    }

    /** MSG-NN-02: la acción necesita una fila seleccionada (VR-01). */
    public void avisarSinSeleccion() {
        mostrarAviso(Mensajes.texto("MSG-" + cus + "-02"), true);
    }

    public void mostrarAviso(String texto, boolean esError) {
        aviso.setText(texto == null ? " " : texto);
        aviso.setForeground(esError ? Formulario.ROJO : new Color(0x1F, 0x4E, 0x79));
    }

    public Tabla tabla() {
        return tabla;
    }
}
