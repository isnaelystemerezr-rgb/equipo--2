package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlRegistrarParte;
import alimentoanimal.control.ErrorSistema;
import alimentoanimal.entidad.Categoria;
import alimentoanimal.entidad.Encabezado;
import alimentoanimal.entidad.EntidadProductiva;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Pantalla;
import alimentoanimal.interfaz.comun.SelectorEntidad;

import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * PNT-01-01 Datos del parte recibido (CUS-01, pasos 1 a 18). Al continuar abre el formulario de la
 * categoría (PNT-01-02 a 06) con estos datos como encabezado; esta pantalla se conserva para volver
 * a ella si al registrar aparece un duplicado (CA-05).
 */
public class Pnt0101DatosParte extends Pantalla {

    static final Color VERDE = new Color(0x2E, 0x7D, 0x32);
    static final Color AMBAR = new Color(0xB2, 0x6A, 0x00);
    private static final String[] MESES = {"", "01 · enero", "02 · febrero", "03 · marzo", "04 · abril", "05 · mayo",
            "06 · junio", "07 · julio", "08 · agosto", "09 · septiembre", "10 · octubre", "11 · noviembre", "12 · diciembre"};

    /** Pasos 1 a 4: comprueba el grupo (CA-17), carga entidades y parámetros y despliega la pantalla. */
    public static void abrir(VentanaPrincipal ventana, String opcion) {
        if (!CtrlRegistrarParte.tienePermiso(opcion)) {
            Dialogos.aceptar(ventana, "VEN-01-13", "MSG-01-34");          // CA-17
            ventana.menu();
            return;
        }
        CtrlRegistrarParte ctrl = new CtrlRegistrarParte();
        try {
            List<EntidadProductiva> activas = ctrl.iniciar();
            ventana.mostrar(new Pnt0101DatosParte(ventana, ctrl, activas));
        } catch (ErrorSistema e) {
            Dialogos.aceptar(ventana, "VEN-01-11", "MSG-01-31", "id de error", e.codigo());
            ventana.menu();
        }
    }

    private final CtrlRegistrarParte ctrl;
    private final List<EntidadProductiva> activas;
    private final Formulario form = new Formulario();
    private final JLabel aviso = aviso("1.00");
    private final SelectorEntidad entidad = new SelectorEntidad("— Seleccione una entidad —", true);
    private final JComboBox<String> categoria = new JComboBox<>();
    private final JComboBox<String> mes = new JComboBox<>(MESES);
    private final JComboBox<String> anio = new JComboBox<>();
    private final CampoTexto recepcion = new CampoTexto("dd/mm/aaaa", 10);
    private final JComboBox<String> medio = new JComboBox<>(new String[] {"", "Papel", "Excel"});
    private final CampoTexto planilla = CampoTexto.conCaracteres("letras, números, - y /", 30, "[A-Za-z0-9/-]");
    private final JTextField limite = new JTextField(10);
    private final JLabel indicador = new JLabel(" ");
    private final JButton continuar = boton("1.09", "Continuar", true);
    private LocalDate fechaLimite;

    public Pnt0101DatosParte(VentanaPrincipal ventana, CtrlRegistrarParte ctrl, List<EntidadProductiva> activas) {
        super(ventana);
        this.ctrl = ctrl;
        this.activas = activas;

        // 1.01: desplegable con las entidades activas que registró el Coordinador (CUS-20), ordenadas por nombre;
        // el filtro de arriba es opcional y acorta la lista cuando hay muchas.
        entidad.setEntidades(activas);
        entidad.alCambiar(() -> {
            if (entidad.seleccionada() != null) form.limpiar("1.01");
            refrescarAviso();
        });
        form.agregar("1.01", "Entidad productiva", entidad.combo(), entidad);

        categoria.addItem("");
        for (Categoria c : Categoria.values()) {
            categoria.addItem(c.nombre);
        }
        form.agregar("1.02", "Categoría del parte", categoria);

        anio.addItem("");
        for (int a : ctrl.anios(LocalDate.now())) {
            anio.addItem(String.valueOf(a));
        }
        JPanel periodo = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        periodo.add(new JLabel("Mes "));
        periodo.add(mes);
        periodo.add(new JLabel("   Año "));
        periodo.add(anio);
        mes.addActionListener(e -> calcularLimite());
        anio.addActionListener(e -> calcularLimite());
        form.agregar("1.03", "Período de reporte", mes, periodo);

        recepcion.setText(Formato.fecha(LocalDate.now()));
        recepcion.getDocument().addDocumentListener(cambio(this::actualizarIndicador));
        // Período propuesto: el mes y el año actuales, para que 1.07 y el indicador salgan calculados desde el inicio.
        mes.setSelectedIndex(LocalDate.now().getMonthValue());
        anio.setSelectedItem(String.valueOf(LocalDate.now().getYear()));
        form.agregar("1.04", "Fecha de recepción", recepcion);
        form.agregar("1.05", "Medio de recepción", medio);
        form.agregar("1.06", "N.º de planilla de la entidad (opcional)", planilla);
        limite.setEditable(false);
        limite.setToolTipText("Se calcula automáticamente: quinto día hábil del mes siguiente al período.");
        JLabel nota = new JLabel("(se calcula automáticamente)");
        nota.setFont(nota.getFont().deriveFont(Font.PLAIN, 11f));
        nota.setForeground(new Color(0x60, 0x60, 0x60));
        JPanel pLimite = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pLimite.add(limite);
        pLimite.add(nota);
        form.agregar("1.07", "Fecha límite de entrega", limite, pLimite);
        indicador.setFont(indicador.getFont().deriveFont(Font.BOLD));
        form.agregar("1.08", "Indicador de plazo", indicador);

        continuar.addActionListener(e -> continuar());
        JButton cancelar = boton("1.10", "Cancelar", false);
        cancelar.addActionListener(e -> {
            if (puedeSalir()) ventana.menu();
        });

        // Al corregir un campo se quita su marca de error
        categoria.addActionListener(e -> form.limpiar("1.02"));
        mes.addActionListener(e -> form.limpiar("1.03"));
        anio.addActionListener(e -> form.limpiar("1.03"));
        recepcion.getDocument().addDocumentListener(cambio(() -> form.limpiar("1.04")));
        medio.addActionListener(e -> form.limpiar("1.05"));
        planilla.getDocument().addDocumentListener(cambio(() -> form.limpiar("1.06")));

        add(aviso, BorderLayout.NORTH);
        add(arriba(form), BorderLayout.CENTER);
        add(botonera(continuar, cancelar), BorderLayout.SOUTH);
    }

    @Override
    public String cus() {
        return "01";
    }

    @Override
    public String titulo() {
        return "Registrar parte primario — Datos del parte recibido";
    }

    @Override
    public JButton botonPorDefecto() {
        return continuar;
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-01-12", "MSG-01-33", "Iniciar sesión"};
    }

    /** Pasos 19-21 (CA-01): con datos escritos pide confirmar la cancelación. */
    @Override
    public boolean puedeSalir() {
        return !hayDatos() || Dialogos.ven(this, "VEN-01-01", "MSG-01-32",
                new String[] {"Sí, cancelar", "Continuar editando"}) == 0;
    }

    private boolean hayDatos() {
        YearMonth p = periodo();
        return entidad.seleccionada() != null || entidad.hayFiltro() || categoria.getSelectedIndex() > 0
                || (p != null && !p.equals(YearMonth.now())) || medio.getSelectedIndex() > 0
                || !planilla.getText().isBlank() || !recepcion.getText().equals(Formato.fecha(LocalDate.now()));
    }

    /**
     * Aviso sobre el formulario: entidad sin resultados en el desplegable (pasos 5-7, CA-02) o fuera de plazo
     * (CA-14, MSG-01-30).
     */
    private void refrescarAviso() {
        if (entidad.sinResultados()) {
            mostrarAviso(aviso, Mensajes.texto("MSG-01-01") + " Solo se listan entidades activas; si falta una,"
                    + " el Coordinador debe darla de alta o reactivarla (CUS-20, CUS-25).", true);
            return;
        }
        mostrarAviso(aviso, textoFueraDePlazo(), false);
        aviso.setForeground(AMBAR);
    }

    /** Paso 9: al elegir mes y año calcula la fecha límite (V-02). */
    private void calcularLimite() {
        fechaLimite = null;
        YearMonth p = periodo();
        if (p != null) {
            try {
                fechaLimite = ctrl.fechaLimite(p);
            } catch (ErrorSistema e) {
                Dialogos.aceptar(this, "VEN-01-11", "MSG-01-31", "id de error", e.codigo());
            }
        }
        limite.setText(Formato.fecha(fechaLimite));
        actualizarIndicador();
    }

    /** Pasos 10 y 12: «En plazo» (verde) o «FUERA DE PLAZO» (ámbar) y el aviso MSG-01-30, que no bloquea. */
    private void actualizarIndicador() {
        LocalDate r = Formato.fecha(recepcion.getText());
        if (fechaLimite == null || r == null) {
            indicador.setText(" ");
        } else {
            boolean fuera = r.isAfter(fechaLimite);
            indicador.setText(fuera ? "FUERA DE PLAZO" : "En plazo");
            indicador.setForeground(fuera ? AMBAR : VERDE);
        }
        refrescarAviso();
    }

    private String textoFueraDePlazo() {
        LocalDate r = Formato.fecha(recepcion.getText());
        if (fechaLimite == null || r == null || !r.isAfter(fechaLimite)) {
            return null;
        }
        return Mensajes.texto("MSG-01-30", "fecha", Formato.fecha(r), "fecha límite", Formato.fecha(fechaLimite));
    }

    private YearMonth periodo() {
        if (mes.getSelectedIndex() <= 0 || anio.getSelectedIndex() <= 0) {
            return null;
        }
        return YearMonth.of(Integer.parseInt((String) anio.getSelectedItem()), mes.getSelectedIndex());
    }

    /** Pasos 14 a 18: V-01, entidad activa, duplicado y apertura del formulario de la categoría. */
    private void continuar() {
        YearMonth p = periodo();
        Categoria c = categoria.getSelectedIndex() > 0 ? Categoria.values()[categoria.getSelectedIndex() - 1] : null;
        CtrlRegistrarParte.EncabezadoValidado v = ctrl.validarEncabezado(entidad.seleccionada(), c,
                p == null ? null : p.getMonthValue(), p == null ? null : p.getYear(), recepcion.getText(),
                medio.getSelectedIndex() > 0 ? (String) medio.getSelectedItem() : null, planilla.getText(),
                fechaLimite, LocalDate.now());
        form.mostrar(v.errores());                                                       // CA-04, estado 2
        if (v.errores().hay()) {
            return;
        }
        if (!comprobarYSeguir(v.encabezado())) {
            return;
        }
        ventana.mostrar(FormularioParte.de(ventana, ctrl, v.encabezado(), this));
    }

    /**
     * Pasos 16-17 y 52: la entidad sigue activa (VEN-01-10) y no hay parte duplicado (VEN-01-02). Si hay
     * duplicado vuelve a esta pantalla para cambiar entidad, categoría o período. Devuelve true si se puede seguir.
     */
    boolean comprobarYSeguir(Encabezado h) {
        CtrlRegistrarParte.Comprobacion c;
        try {
            c = ctrl.comprobar(h);
        } catch (ErrorSistema e) {
            Dialogos.aceptar(ventana, "VEN-01-11", "MSG-01-31", "id de error", e.codigo());
            return false;
        }
        switch (c.estado()) {
            case ENTIDAD_INACTIVA -> {
                Dialogos.aceptar(ventana, "VEN-01-10", "MSG-01-35");                       // CA-03
                return false;
            }
            case DUPLICADO -> {
                Dialogos.aceptar(ventana, "VEN-01-02", "MSG-01-07",                         // CA-05
                        CtrlRegistrarParte.datosDuplicado(h, c.numeroExistente()));
                volverAqui();
                return false;
            }
            default -> {
                return true;
            }
        }
    }

    /** CA-05: deja al usuario en PNT-01-01, en la entidad (1.01). */
    void volverAqui() {
        if (ventana.actual() != this) {
            ventana.mostrar(this);
        }
        entidad.combo().requestFocusInWindow();
    }

    private static DocumentListener cambio(Runnable r) {
        return new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { r.run(); }
            public void removeUpdate(DocumentEvent e) { r.run(); }
            public void changedUpdate(DocumentEvent e) { r.run(); }
        };
    }

    /** Período como mm/aaaa (encabezado H.03). */
    static String mesAnio(YearMonth p) {
        return String.format("%02d/%d", p.getMonthValue(), p.getYear());
    }
}
