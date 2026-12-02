package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlSolicitarRectificacion;
import alimentoanimal.control.Errores;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.Parte;
import alimentoanimal.interfaz.comun.Archivos;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.PanelDesplazable;
import alimentoanimal.interfaz.comun.Pantalla;
import alimentoanimal.interfaz.comun.TablaEditable;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.util.List;

/**
 * PNT-03-01 Solicitar rectificación (CUS-03). Se abre desde PNT-02-02 con el resultado «Objetar»; el parte
 * sigue reservado por CUS-02 mientras esta pantalla está abierta, y «Cancelar» vuelve a PNT-02-02.
 */
class Pnt0301SolicitarRectificacion extends Pantalla {

    /** Pasos 2 a 5: rol, estado del parte, objeciones previas (VEN-03-03) y despliegue. */
    static void abrir(VentanaPrincipal ventana, Pnt0202VerificarParte llamador, Parte parte, Pnt0201PartesPendientes lista) {
        if (!CtrlSolicitarRectificacion.tienePermiso("Solicitar rectificación de datos")) {
            Dialogos.aceptar(ventana, "VEN-03-07", "MSG-03-13");                          // CA-09
            ventana.menu();
            return;
        }
        CtrlSolicitarRectificacion ctrl = new CtrlSolicitarRectificacion();
        CtrlSolicitarRectificacion.Inicio ini = llamador.conReintento("VEN-03-06", "MSG-03-11", () -> ctrl.iniciar(parte));
        if (ini == null) {
            return;
        }
        if (ini.estadoActual() == null && ini.objecionesPrevias() > 0 && Dialogos.ven(llamador, "VEN-03-03", "MSG-03-15",
                new String[] {"Continuar", "Cancelar"}, "n", ini.objecionesPrevias() + 1) != 0) {
            return;                                                                         // CA-05: sigue en PNT-02-02
        }
        ventana.mostrar(new Pnt0301SolicitarRectificacion(ventana, ctrl, llamador, parte, lista, ini));
    }

    private final CtrlSolicitarRectificacion ctrl;
    private final Pnt0202VerificarParte llamador;
    private final Parte parte;
    private final Pnt0201PartesPendientes lista;
    private final Formulario form = new Formulario();
    private final JLabel aviso = aviso("1.00");
    private final JCheckBox[] motivos = new JCheckBox[Listas.MOTIVOS_OBJECION.size()];
    private final TablaEditable senalamientos;
    private final JTextArea explicacion = new JTextArea(3, 40);
    private final JButton guardar = boton("1.06", "Guardar objeción", true);

    private Pnt0301SolicitarRectificacion(VentanaPrincipal ventana, CtrlSolicitarRectificacion ctrl,
                                          Pnt0202VerificarParte llamador, Parte parte, Pnt0201PartesPendientes lista,
                                          CtrlSolicitarRectificacion.Inicio ini) {
        super(ventana);
        this.ctrl = ctrl;
        this.llamador = llamador;
        this.parte = parte;
        this.lista = lista;

        form.agregar("1.01", "Datos del parte", datos());
        JPanel pMotivos = new JPanel(new GridLayout(2, 2, 12, 2));
        for (int i = 0; i < motivos.length; i++) {
            motivos[i] = new JCheckBox(Listas.MOTIVOS_OBJECION.get(i));
            motivos[i].addActionListener(e -> form.limpiar("1.02"));
            pMotivos.add(motivos[i]);
        }
        form.agregar("1.02", "Motivos de objeción", motivos[0], pMotivos);
        senalamientos = new TablaEditable(Listas.SECCIONES_PARTE, "Sección o campo", new String[] {"Descripción (10 a 300 caracteres)"},
                new CampoTexto[] {new CampoTexto(null, 300)}, CtrlSolicitarRectificacion.MAX_SENALAMIENTOS,
                x -> Listas.SECCION_OTRO.equals(x),
                seccion -> form.marcar("1.03", Mensajes.texto("MSG-03-06", "sección", seccion)),
                () -> form.marcar("1.03", Mensajes.texto("MSG-03-14")));
        senalamientos.tabla().getColumnModel().getColumn(0).setPreferredWidth(200);
        senalamientos.tabla().getColumnModel().getColumn(1).setPreferredWidth(480);
        senalamientos.tabla().getModel().addTableModelListener(e -> form.limpiar("1.03"));
        form.agregar("1.03", "Señalamientos", senalamientos.tabla(), senalamientos);
        explicacion.setLineWrap(true);
        explicacion.setWrapStyleWord(true);
        explicacion.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { form.limpiar("1.04"); }
            public void removeUpdate(DocumentEvent e) { form.limpiar("1.04"); }
            public void changedUpdate(DocumentEvent e) { form.limpiar("1.04"); }
        });
        form.agregar("1.04", "Explicación general (20 a 500 caracteres, 5 palabras)", explicacion, new JScrollPane(explicacion));
        JTextField plazo = new JTextField(Formato.fechaHora(ini.plazo()), 16);
        plazo.setEditable(false);
        form.agregar("1.05", "Plazo de rectificación", plazo);

        guardar.addActionListener(e -> guardar());
        JButton cancelar = boton("1.07", "Cancelar", false);
        cancelar.addActionListener(e -> {
            if (puedeSalir()) ventana.mostrar(llamador);                                     // pasos 29-31
        });
        if (ini.estadoActual() != null) {
            bloquear(ini.estadoActual());                                                   // CA-04, estado 4
        }
        JScrollPane scroll = new JScrollPane(new PanelDesplazable(form));
        scroll.setBorder(BorderFactory.createEmptyBorder());
        add(aviso, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(botonera(guardar, cancelar), BorderLayout.SOUTH);
    }

    private JPanel datos() {
        JPanel p = new JPanel(new GridLayout(2, 5, 10, 2));
        String[] t = {"N.º de registro", "Entidad", "Categoría", "Período", "Fecha de recepción"};
        String[] v = {parte.numero(), parte.codigoEntidad() + " – " + parte.entidad(), parte.categoria().nombre,
                Pnt0101DatosParte.mesAnio(parte.periodo()), Formato.fecha(parte.fechaRecepcion())};
        for (String x : t) {
            JLabel l = new JLabel(x);
            l.setFont(l.getFont().deriveFont(Font.PLAIN, 11f));
            p.add(l);
        }
        for (String x : v) {
            JTextField f = new JTextField(x, 10);
            f.setEditable(false);
            f.setCaretPosition(0);
            p.add(f);
        }
        return p;
    }

    private void bloquear(String estado) {
        mostrarAviso(aviso, Mensajes.texto("MSG-03-07", "número", parte.numero(), "estado", estado), true);
        guardar.setEnabled(false);
    }

    private boolean[] marcados() {
        boolean[] r = new boolean[motivos.length];
        for (int i = 0; i < r.length; i++) r[i] = motivos[i].isSelected();
        return r;
    }

    /** Pasos 12 a 28. */
    private void guardar() {
        List<String[]> filas = senalamientos.filas();
        Errores e = CtrlSolicitarRectificacion.validar(marcados(), filas, explicacion.getText());
        form.mostrar(e);                                                                    // CA-01 a CA-03
        if (e.hay() || Dialogos.ven(this, "VEN-03-01", "MSG-03-09", new String[] {"Sí, objetar", "No"},
                "número", parte.numero()) != 0) {
            return;
        }
        CtrlSolicitarRectificacion.Objetada o = conReintento("VEN-03-06", "MSG-03-11",
                () -> ctrl.objetar(parte, marcados(), filas, explicacion.getText()));
        if (o == null) {
            return;                                                                         // CA-08: conserva lo escrito
        }
        if (o.estadoActual() != null) {
            bloquear(o.estadoActual());                                                     // CA-04
            return;
        }
        alCerrar();                                                                         // libera la reserva de CUS-02
        if (Dialogos.ven(this, "VEN-03-02", "MSG-03-08", new String[] {"Descargar notificación", "Aceptar"},
                "número", parte.numero(), "dd/mm/aaaa hh:mm", Formato.fechaHora(o.fechaLimite()),
                "número de notificación", o.numero()) == 0) {
            Archivos.guardar(this, o.archivo(), o.pdf());                                   // paso 26
        }
        lista.recargar();                                                                   // paso 28
        ventana.mostrar(lista);
    }

    private boolean hayDatos() {
        boolean marcado = false;
        for (boolean b : marcados()) marcado |= b;
        boolean filas = senalamientos.filas().stream().anyMatch(f -> !f[0].isBlank() || !f[1].isBlank());
        return marcado || filas || !explicacion.getText().isBlank();
    }

    /** Pasos 30-31 (CA-06). */
    @Override
    public boolean puedeSalir() {
        return !hayDatos() || Dialogos.ven(this, "VEN-03-04", "MSG-03-10", new String[] {"Salir", "Seguir editando"}) == 0;
    }

    @Override
    public Pantalla llamador() {
        return llamador;
    }

    @Override
    public void alCerrar() {
        llamador.alCerrar();
    }

    @Override
    public String cus() {
        return "03";
    }

    @Override
    public String titulo() {
        return "Solicitar rectificación — " + parte.numero();
    }

    @Override
    public JButton botonPorDefecto() {
        return guardar;
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-03-05", "MSG-03-12", "Ir a inicio de sesión"};
    }
}
