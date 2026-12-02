package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlConsultarObjecionesVencidas;
import alimentoanimal.control.CtrlConsultarObjecionesVencidas.Impedimento;
import alimentoanimal.entidad.EntidadProductiva;
import alimentoanimal.entidad.ParteObjetado;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Pantalla;
import alimentoanimal.interfaz.comun.SelectorEntidad;
import alimentoanimal.interfaz.comun.Tabla;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.AWTEvent;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.EventQueue;
import java.awt.FlowLayout;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** PNT-06-01 Objeciones vencidas (CUS-06). Es una consulta: no guarda nada. */
class Pnt0601ObjecionesVencidas extends Pantalla {

    /** Pasos 1 a 7. */
    static void abrir(VentanaPrincipal ventana, Pnt0501ObjecionesVencidas menu, String opcion) {
        if (!CtrlConsultarObjecionesVencidas.tienePermiso(opcion)) {                         // CA-09
            Dialogos.aceptar(ventana, "VEN-06-06", "MSG-06-09");
            ventana.menu();
            return;
        }
        Pnt0601ObjecionesVencidas p = new Pnt0601ObjecionesVencidas(ventana, menu, new CtrlConsultarObjecionesVencidas());
        List<EntidadProductiva> entidades = p.conReintento("VEN-06-04", "MSG-06-07", p.ctrl::entidades);
        if (entidades != null) {
            p.entidad.setEntidades(entidades);
        }
        p.recargar();                                                                         // CA-07: si se cancela, lista vacía
        ventana.mostrar(p);
    }

    private final CtrlConsultarObjecionesVencidas ctrl;
    private final Pnt0501ObjecionesVencidas menu;
    private final SelectorEntidad entidad = new SelectorEntidad("Todas", false);
    private final CampoTexto periodo = new CampoTexto("mm/aaaa", 7);
    private final Border bordePeriodo = periodo.getBorder();
    private final JLabel errorPeriodo = new JLabel(" ");
    private final JLabel aviso = aviso("1.00");
    private final Tabla tabla;
    private final JScrollPane scrollTabla;
    private final Border bordeTabla;
    private final JButton incumplimiento = boton("1.04", "Registrar incumplimiento", true);
    private final JButton prorroga = boton("1.05", "Conceder prórroga", false);
    private List<ParteObjetado> mostrados = new ArrayList<>();

    private Pnt0601ObjecionesVencidas(VentanaPrincipal ventana, Pnt0501ObjecionesVencidas menu,
                                      CtrlConsultarObjecionesVencidas ctrl) {
        super(ventana);
        this.ctrl = ctrl;
        this.menu = menu;
        tabla = new Tabla("Entidad", "Parte", "Notificación", "Fecha límite", "Horas de retraso", "Prórroga") {
            /** Paso 11: cada clic marca o desmarca la fila sin tocar las demás. */
            @Override
            public void changeSelection(int fila, int columna, boolean alternar, boolean extender) {
                AWTEvent e = EventQueue.getCurrentEvent();
                super.changeSelection(fila, columna, alternar || (e instanceof MouseEvent && !extender), extender);
            }
        };
        tabla.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        tabla.setName("1.03");
        tabla.anchos(240, 140, 140, 130, 110, 80);
        tabla.textoVacio("No hay objeciones vencidas.");
        tabla.getSelectionModel().addListSelectionListener(e -> alCambiarSeleccion());
        scrollTabla = new JScrollPane(tabla);
        bordeTabla = scrollTabla.getBorder();

        entidad.combo().setName("1.01");
        entidad.alCambiar(this::filtrar);
        periodo.setName("1.02");
        periodo.setColumns(7);
        errorPeriodo.setForeground(Formulario.ROJO);
        periodo.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { alCambiarPeriodo(false); }
            public void removeUpdate(DocumentEvent e) { alCambiarPeriodo(false); }
            public void changedUpdate(DocumentEvent e) { alCambiarPeriodo(false); }
        });
        periodo.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                alCambiarPeriodo(true);
            }
        });

        incumplimiento.addActionListener(e -> registrarIncumplimiento());
        prorroga.addActionListener(e -> concederProrroga());
        JButton volver = boton("1.06", "Volver", false);
        volver.addActionListener(e -> menu.volverDeConsulta(this));                           // pasos 23-24

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filtros.add(new JLabel("Entidad"));
        filtros.add(entidad);
        filtros.add(new JLabel("Período"));
        filtros.add(periodo);
        JPanel arriba = new JPanel(new BorderLayout(0, 2));
        arriba.add(filtros, BorderLayout.NORTH);
        arriba.add(errorPeriodo, BorderLayout.CENTER);
        arriba.add(aviso, BorderLayout.SOUTH);
        add(arriba, BorderLayout.NORTH);
        add(scrollTabla, BorderLayout.CENTER);
        add(botonera(incumplimiento, prorroga, volver), BorderLayout.SOUTH);
    }

    /** Las filas marcadas, en el orden de la lista. */
    List<ParteObjetado> seleccion() {
        List<ParteObjetado> r = new ArrayList<>();
        for (int f : tabla.getSelectedRows()) r.add(mostrados.get(f));
        return r;
    }

    /** Paso 12: 1.04 y 1.05 solo se habilitan con al menos una fila marcada. */
    private void alCambiarSeleccion() {
        boolean hay = tabla.getSelectedRowCount() > 0;
        incumplimiento.setEnabled(hay);
        prorroga.setEnabled(hay);
        if (hay) {
            scrollTabla.setBorder(bordeTabla);
            if (!mostrados.isEmpty()) mostrarAviso(aviso, null, false);
        }
    }

    /** Paso 9 (CA-03): el período se valida si se escribió; si no cumple se marca y no se recarga la lista. */
    private void alCambiarPeriodo(boolean alSalir) {
        if (CtrlConsultarObjecionesVencidas.periodoValido(periodo.getText())) {
            periodo.setBorder(bordePeriodo);
            errorPeriodo.setText(" ");
            if (!alSalir) filtrar();
        } else if (alSalir || periodo.getText().length() == 7) {
            periodo.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Formulario.ROJO, 2), bordePeriodo));
            errorPeriodo.setText(Mensajes.texto("MSG-06-04"));
        }
    }

    private void filtrar() {
        if (CtrlConsultarObjecionesVencidas.periodoValido(periodo.getText())) {
            recargar();
        }
    }

    /** Pasos 3 a 7 y 10: lee de nuevo las vencidas (VR-01) y aplica los filtros; la selección se limpia. */
    void recargar() {
        List<ParteObjetado> todas = conReintento("VEN-06-04", "MSG-06-07", ctrl::vencidas);
        int idEntidad = entidad.seleccionada() == null ? 0 : entidad.seleccionada().id();
        String p = CtrlConsultarObjecionesVencidas.periodoValido(periodo.getText()) ? periodo.getText() : "";
        mostrados = todas == null ? new ArrayList<>() : CtrlConsultarObjecionesVencidas.filtrar(todas, idEntidad, p);
        List<Object[]> filas = new ArrayList<>();
        for (ParteObjetado x : mostrados) {
            filas.add(new Object[] {x.parte().entidad(), x.parte().numero(), x.objecion().numero(),
                    Formato.fechaHora(x.objecion().fechaLimite()), x.horasRetraso(), x.objecion().prorroga() ? "Sí" : "No"});
        }
        tabla.filas(filas);
        scrollTabla.setBorder(bordeTabla);
        alCambiarSeleccion();
        mostrarAviso(aviso, todas != null && mostrados.isEmpty() ? Mensajes.texto("MSG-06-01") : null, false);  // CA-01
    }

    /** Pasos 13 a 17 (también desde 1.03 de PNT-05-01). */
    void registrarIncumplimiento() {
        List<ParteObjetado> sel = seleccion();
        if (puedeSeguir(sel, conReintento("VEN-06-04", "MSG-06-07",
                () -> Optional.ofNullable(ctrl.antesDeIncumplimiento(sel))))) {
            Pnt0701RegistrarIncumplimiento.abrir(ventana, this, sel);
        }
    }

    /** Pasos 18 a 22 (también desde 1.04 de PNT-05-01). */
    void concederProrroga() {
        List<ParteObjetado> sel = seleccion();
        if (puedeSeguir(sel, conReintento("VEN-06-04", "MSG-06-07",
                () -> Optional.ofNullable(ctrl.antesDeProrroga(sel))))) {
            Pnt0801ConcederProrroga.abrir(ventana, this, sel.get(0));
        }
    }

    /** Muestra lo que impide seguir (CA-02, 04, 05 y 06); true si no hay impedimento. */
    private boolean puedeSeguir(List<ParteObjetado> sel, Optional<Impedimento> r) {
        if (r == null) {
            return false;                                                                     // se canceló el error
        }
        if (r.isEmpty()) {
            return true;
        }
        Impedimento i = r.get();
        if (i.ven() == null) {                                                                // CA-02, estado 3
            mostrarAviso(aviso, i.texto(), true);
            scrollTabla.setBorder(BorderFactory.createLineBorder(Formulario.ROJO, 2));
            return false;
        }
        Dialogos.texto(this, i.ven(), Mensajes.tipo(i.msg()), i.texto(), new String[] {"Aceptar"});
        if ("VEN-06-02".equals(i.ven())) {
            recargar();                                                                       // CA-06
        }
        return false;
    }

    @Override
    public Pantalla llamador() {
        return menu;
    }

    @Override
    public String cus() {
        return "06";
    }

    @Override
    public String titulo() {
        return "Consultar objeciones vencidas";
    }

    @Override
    public JButton botonPorDefecto() {
        return incumplimiento;
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-06-05", "MSG-06-08", "Ir a inicio de sesión"};
    }
}
