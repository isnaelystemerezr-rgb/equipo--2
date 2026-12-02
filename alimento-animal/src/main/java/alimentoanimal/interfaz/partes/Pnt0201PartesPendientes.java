package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlVerificarParte;
import alimentoanimal.entidad.EntidadProductiva;
import alimentoanimal.entidad.Parte;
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
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** PNT-02-01 Partes pendientes de verificación (CUS-02, pasos 1 a 12). */
public class Pnt0201PartesPendientes extends Pantalla {

    /** Pasos 1 a 5: comprueba el grupo (MSG-02-13), lee los partes «Recibido» y despliega la lista. */
    public static void abrir(VentanaPrincipal ventana, String opcion) {
        abrir(ventana, opcion, false);
    }

    /** CUS-03: misma lista, pero con el aviso de que se objeta al revisar el parte. */
    public static void abrir(VentanaPrincipal ventana, String opcion, boolean paraObjetar) {
        if (!CtrlVerificarParte.tienePermiso(opcion)) {
            Dialogos.aceptar(ventana, "VEN-02-07", "MSG-02-13");
            ventana.menu();
            return;
        }
        Pnt0201PartesPendientes p = new Pnt0201PartesPendientes(ventana, new CtrlVerificarParte(), paraObjetar);
        List<EntidadProductiva> entidades = p.conReintento("VEN-02-06", "MSG-02-11", p.ctrl::entidades);
        if (entidades == null || !p.recargar()) {
            ventana.menu();
            return;
        }
        p.entidad.setEntidades(entidades);
        ventana.mostrar(p);
    }

    private final CtrlVerificarParte ctrl;
    private final boolean paraObjetar;
    private final SelectorEntidad entidad = new SelectorEntidad("Todas", false);
    private final CampoTexto periodo = new CampoTexto("mm/aaaa", 7);
    private final Border bordePeriodo = periodo.getBorder();
    private final JComboBox<String> indicador = new JComboBox<>(new String[] {CtrlVerificarParte.TODOS,
            CtrlVerificarParte.EN_PLAZO, CtrlVerificarParte.FUERA_DE_PLAZO});
    private final JLabel errorPeriodo = new JLabel(" ");
    private final JLabel aviso = aviso("2.00");
    private final Tabla tabla = new Tabla("Entidad", "N.º de registro", "Categoría", "Período", "Fecha de recepción",
            "Indicador de plazo", "Adjuntos");
    private final JButton verificar = boton("2.05", "Verificar", true);
    private List<Parte> mostrados = new ArrayList<>();

    private Pnt0201PartesPendientes(VentanaPrincipal ventana, CtrlVerificarParte ctrl, boolean paraObjetar) {
        super(ventana);
        this.ctrl = ctrl;
        this.paraObjetar = paraObjetar;
        verificar.setText(paraObjetar ? "Revisar y objetar" : "Verificar");
        entidad.combo().setName("2.01");
        periodo.setName("2.02");
        periodo.setColumns(7);
        indicador.setName("2.03");
        tabla.setName("2.04");
        tabla.anchos(220, 130, 170, 60, 110, 110, 60);
        errorPeriodo.setForeground(Formulario.ROJO);

        entidad.alCambiar(this::recargar);
        indicador.addActionListener(e -> recargar());
        periodo.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { alCambiarPeriodo(); }
            public void removeUpdate(DocumentEvent e) { alCambiarPeriodo(); }
            public void changedUpdate(DocumentEvent e) { alCambiarPeriodo(); }
        });
        verificar.addActionListener(e -> verificar());
        JButton volver = boton("2.06", "Volver", false);
        volver.addActionListener(e -> ventana.menu());

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filtros.add(new JLabel("Entidad"));
        filtros.add(entidad);
        filtros.add(new JLabel("Período"));
        filtros.add(periodo);
        filtros.add(new JLabel("Indicador de plazo"));
        filtros.add(indicador);
        JPanel cabecera = new JPanel(new BorderLayout(0, 2));
        if (paraObjetar) {
            JLabel pista = new JLabel(Mensajes.texto("MSG-03-16"));
            pista.setForeground(new Color(0x1F, 0x4E, 0x79));
            cabecera.add(pista, BorderLayout.NORTH);
        }
        cabecera.add(filtros, BorderLayout.SOUTH);
        JPanel arriba = new JPanel(new BorderLayout(0, 2));
        arriba.add(cabecera, BorderLayout.NORTH);
        arriba.add(errorPeriodo, BorderLayout.CENTER);
        arriba.add(aviso, BorderLayout.SOUTH);
        add(arriba, BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(botonera(verificar, volver), BorderLayout.SOUTH);
    }

    @Override
    public String cus() {
        return paraObjetar ? "03" : "02";
    }

    @Override
    public String titulo() {
        return paraObjetar ? "Solicitar rectificación de datos — Partes pendientes"
                : "Verificar parte primario — Partes pendientes de verificación";
    }

    @Override
    public JButton botonPorDefecto() {
        return verificar;
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-02-05", "MSG-02-12", "Ir a inicio de sesión"};
    }

    /** Paso 7: el período debe ser mm/aaaa válido y no futuro; si no, se marca y no se filtra. */
    private void alCambiarPeriodo() {
        if (CtrlVerificarParte.periodoValido(periodo.getText(), LocalDate.now())) {
            periodo.setBorder(bordePeriodo);
            errorPeriodo.setText(" ");
            recargar();
        } else if (periodo.getText().length() == 7) {
            periodo.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Formulario.ROJO, 2), bordePeriodo));
            errorPeriodo.setText("Período: mm/aaaa, con mes de 01 a 12, año de 4 cifras y no futuro.");
        }
    }

    /** Pasos 3, 5 y 8: lee de nuevo los partes «Recibido» y aplica los filtros (Y lógico). */
    boolean recargar() {
        List<Parte> todos = conReintento("VEN-02-06", "MSG-02-11", ctrl::pendientes);
        if (todos == null) {
            return false;
        }
        int idEntidad = entidad.seleccionada() == null ? 0 : entidad.seleccionada().id();
        String p = CtrlVerificarParte.periodoValido(periodo.getText(), LocalDate.now()) ? periodo.getText() : "";
        mostrados = CtrlVerificarParte.filtrar(todos, idEntidad, p, (String) indicador.getSelectedItem());
        List<Object[]> filas = new ArrayList<>();
        for (Parte x : mostrados) {
            filas.add(new Object[] {x.entidad(), x.numero(), x.categoria().nombre, Pnt0101DatosParte.mesAnio(x.periodo()),
                    Formato.fecha(x.fechaRecepcion()), x.fueraDePlazo() ? "FUERA DE PLAZO" : "En plazo", x.adjuntos()});
        }
        tabla.filas(filas);
        boolean vacia = mostrados.isEmpty();
        verificar.setEnabled(!vacia);                                                   // CA-01, estado 2
        mostrarAviso(aviso, vacia ? Mensajes.texto("MSG-02-01") : null, false);
        return true;
    }

    /** Pasos 9 a 13: comprueba la selección y el estado, reserva el parte y abre PNT-02-02. */
    private void verificar() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            mostrarAviso(aviso, Mensajes.texto("MSG-02-02"), true);                       // CA-02, estado 3
            return;
        }
        Parte elegido = mostrados.get(fila);
        CtrlVerificarParte.Apertura a = conReintento("VEN-02-06", "MSG-02-11", () -> ctrl.abrir(elegido.id()));
        if (a == null) {
            return;
        }
        if (a.reserva() == null) {                                                       // CA-03
            Dialogos.aceptar(this, "VEN-02-04", "MSG-02-03", "número", a.parte().numero(), "estado", a.estadoActual());
            recargar();
            return;
        }
        CtrlVerificarParte.Declarado d = conReintento("VEN-02-06", "MSG-02-11", () -> ctrl.declarado(a.parte()));
        if (d == null) {
            a.reserva().close();
            return;
        }
        ventana.mostrar(new Pnt0202VerificarParte(ventana, ctrl, a, d, this, paraObjetar));
    }
}
