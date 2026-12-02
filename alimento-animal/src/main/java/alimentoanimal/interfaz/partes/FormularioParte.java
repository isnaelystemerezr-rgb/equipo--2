package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlRegistrarParte;
import alimentoanimal.control.ErrorSistema;
import alimentoanimal.entidad.Concepto;
import alimentoanimal.entidad.Encabezado;
import alimentoanimal.entidad.ParteNuevo;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Pantalla;
import alimentoanimal.interfaz.comun.PanelDesplazable;
import alimentoanimal.interfaz.comun.TablaEditable;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Base de los formularios de categoría PNT-01-02 a PNT-01-06 (CUS-01, pasos 22 a 61): encabezado H.01
 * a H.06 de solo lectura, los campos de la categoría (los agrega cada subclase en su constructor y luego
 * llama a {@link #terminar()}), los documentos adjuntos, las observaciones y los botones «Registrar
 * parte» y «Cancelar». Aquí está la secuencia de validación y registro común a las cinco categorías.
 */
abstract class FormularioParte extends Pantalla {

    /** Paso 18: abre el formulario de la categoría elegida en PNT-01-01. */
    static FormularioParte de(VentanaPrincipal v, CtrlRegistrarParte ctrl, Encabezado h, Pnt0101DatosParte origen) {
        return switch (h.categoria()) {
            case VACUNO -> new Pnt0102GanadoVacuno(v, ctrl, h, origen);
            case MENOR -> new Pnt0103GanadoMenor(v, ctrl, h, origen);
            case PORCINO -> new Pnt0104SiembrasPorcino(v, ctrl, h, origen);
            case AVICOLA -> new Pnt0105SiembrasAvicola(v, ctrl, h, origen);
            case LABORAL -> new Pnt0106FuerzaLaboral(v, ctrl, h, origen);
        };
    }

    protected final CtrlRegistrarParte ctrl;
    protected final Encabezado h;
    private final Pnt0101DatosParte origen;
    protected final Formulario form = new Formulario();
    private final JLabel banner = aviso("banner");
    private final Map<String, JComponent> entradas = new LinkedHashMap<>();
    private final Map<String, TablaEditable> tablas = new LinkedHashMap<>();
    private PanelAdjuntos adjuntos;
    private final JTextArea observaciones = area(500);
    private final JButton botonRegistrar;

    protected FormularioParte(VentanaPrincipal ventana, CtrlRegistrarParte ctrl, Encabezado h, Pnt0101DatosParte origen) {
        super(ventana);
        this.ctrl = ctrl;
        this.h = h;
        this.origen = origen;
        botonRegistrar = boton(Integer.parseInt(h.categoria().pantalla) + "." + idBoton(0), "Registrar parte", true);
    }

    /** Agrega adjuntos, observaciones, botones y el encabezado; la subclase lo llama al final de su constructor. */
    protected void terminar() {
        int p = Integer.parseInt(h.categoria().pantalla);
        adjuntos = new PanelAdjuntos(ctrl, h.categoria());
        form.agregar(CtrlRegistrarParte.idAdjuntos(h.categoria()), "Documentos adjuntos", adjuntos, adjuntos);
        form.agregar(CtrlRegistrarParte.idObservaciones(h.categoria()), "Observaciones (opcional)", observaciones,
                new JScrollPane(observaciones));
        observaciones.getDocument().addDocumentListener(cambio(() -> form.limpiar(CtrlRegistrarParte.idObservaciones(h.categoria()))));
        botonRegistrar.addActionListener(e -> registrarParte());
        JButton cancelar = boton(p + "." + idBoton(1), "Cancelar", false);
        cancelar.addActionListener(e -> {
            if (puedeSalir()) ventana.menu();
        });

        JPanel arriba = new JPanel(new BorderLayout(0, 8));
        arriba.add(encabezado(), BorderLayout.NORTH);
        banner.setFont(banner.getFont().deriveFont(Font.BOLD));
        arriba.add(banner, BorderLayout.SOUTH);
        JScrollPane scroll = new JScrollPane(new PanelDesplazable(form));
        scroll.setBorder(BorderFactory.createEmptyBorder());
        add(arriba, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(botonera(botonRegistrar, cancelar), BorderLayout.SOUTH);
    }

    /** Número del botón «Registrar parte» (2.12, 3.10, 4.12, 5.14, 6.11); «Cancelar» es el siguiente. */
    private String idBoton(int desplazamiento) {
        int base = switch (h.categoria()) {
            case VACUNO, PORCINO -> 12;
            case MENOR -> 10;
            case AVICOLA -> 14;
            case LABORAL -> 11;
        };
        return String.format("%02d", base + desplazamiento);
    }

    /** H.01 a H.06: entidad, categoría, período, fecha de recepción, fecha límite e indicador. */
    private JPanel encabezado() {
        JPanel p = new JPanel(new GridLayout(2, 6, 10, 2));
        String[] titulos = {"Entidad", "Categoría", "Período", "Fecha de recepción", "Fecha límite", "Indicador de plazo"};
        for (String t : titulos) {
            JLabel l = new JLabel(t);
            l.setFont(l.getFont().deriveFont(Font.PLAIN, 11f));
            p.add(l);
        }
        String[] valores = {h.entidad().codigo() + " – " + h.entidad().nombre(), h.categoria().nombre,
                Pnt0101DatosParte.mesAnio(h.periodo()), Formato.fecha(h.fechaRecepcion()), Formato.fecha(h.fechaLimite()),
                h.fueraDePlazo() ? "FUERA DE PLAZO" : "En plazo"};
        for (int i = 0; i < valores.length; i++) {
            JTextField f = new JTextField(valores[i], 10);
            f.setName("H.0" + (i + 1));
            f.setEditable(false);
            f.setCaretPosition(0);
            if (i == 5) {
                f.setForeground(h.fueraDePlazo() ? Pnt0101DatosParte.AMBAR : Pnt0101DatosParte.VERDE);
                f.setFont(f.getFont().deriveFont(Font.BOLD));
            }
            p.add(f);
        }
        p.setBorder(BorderFactory.createTitledBorder("Datos del parte recibido"));
        return p;
    }

    @Override
    public String cus() {
        return "01";
    }

    @Override
    public String titulo() {
        return "Registrar parte primario — " + h.categoria().nombre;
    }

    @Override
    public JButton botonPorDefecto() {
        return botonRegistrar;
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-01-12", "MSG-01-33", "Iniciar sesión"};
    }

    /** CA-01: el encabezado ya son datos escritos, así que siempre se pide confirmar (VEN-01-01). */
    @Override
    public boolean puedeSalir() {
        return Dialogos.ven(this, "VEN-01-01", "MSG-01-32", new String[] {"Sí, cancelar", "Continuar editando"}) == 0;
    }

    // ------------------------------------------------------------------ campos (para las subclases)

    protected CampoTexto decimal(String id, String etiqueta) {
        return agregar(id, etiqueta, CampoTexto.numero(13, true));
    }

    protected CampoTexto entero(String id, String etiqueta, int digitos) {
        return agregar(id, etiqueta, CampoTexto.numero(digitos, false));
    }

    protected CampoTexto texto(String id, String etiqueta, int maximo) {
        return agregar(id, etiqueta, new CampoTexto(null, maximo));
    }

    /** N.º de certificación o de contrato: letras, números, guion y barra (hasta 30). */
    protected CampoTexto codigo(String id, String etiqueta) {
        return agregar(id, etiqueta, CampoTexto.conCaracteres(null, 30, "[A-Za-z0-9/-]"));
    }

    protected CampoTexto fecha(String id, String etiqueta) {
        return agregar(id, etiqueta, new CampoTexto("dd/mm/aaaa", 10));
    }

    /** Lista Sí · No sin valor por defecto. */
    protected JComboBox<String> siNo(String id, String etiqueta) {
        JComboBox<String> c = new JComboBox<>(new String[] {"", "Sí", "No"});
        return agregar(id, etiqueta, c);
    }

    protected TablaEditable tabla(String id, String etiqueta, List<Concepto> conceptos, String columna,
                                  String[] numeros, boolean[] decimales) {
        TablaEditable t = new TablaEditable(conceptos, columna, numeros, decimales,
                valor -> form.marcar(id, Mensajes.texto("MSG-01-12", "valor", valor)));
        form.agregar(id, etiqueta, t.tabla(), t);
        tablas.put(id, t);
        t.tabla().getModel().addTableModelListener(e -> form.limpiar(id));
        return t;
    }

    protected JTextArea areaTexto(String id, String etiqueta, int maximo) {
        JTextArea a = area(maximo);
        form.agregar(id, etiqueta, a, new JScrollPane(a));
        entradas.put(id, a);
        alCorregir(id, a);
        return a;
    }

    /** Un campo que va dentro de un grupo (6.01 a 6.03): se lee con su clave pero no tiene fila propia. */
    protected <T extends JComponent> T enGrupo(String clave, T componente) {
        entradas.put(clave, componente);
        alCorregir(clave, componente);
        return componente;
    }

    private <T extends JComponent> T agregar(String id, String etiqueta, T componente) {
        form.agregar(id, etiqueta, componente);
        entradas.put(id, componente);
        alCorregir(id, componente);
        return componente;
    }

    /** Al cambiar un campo se quita su marca de error (la de 6.01 a 6.03 es del grupo). */
    private void alCorregir(String id, JComponent c) {
        String campo = id.contains("/") ? id.substring(0, id.indexOf('/')) : id;
        if (c instanceof JTextField t) alCambiar(t, () -> form.limpiar(campo));
        else if (c instanceof JTextArea a) a.getDocument().addDocumentListener(cambio(() -> form.limpiar(campo)));
        else if (c instanceof JComboBox<?> b) b.addActionListener(e -> form.limpiar(campo));
    }

    /** Campo condicional: se muestra u oculta (y limpia), p. ej. 2.08 y 2.09 según 2.07 (paso 28). */
    protected void mostrarCampo(String id, boolean visible) {
        form.visible(id, visible);
        if (!visible) {
            limpiar(entradas.get(id));
        }
        form.revalidate();
    }

    /** Campo que deja de ser obligatorio: se deshabilita y limpia, p. ej. 4.03 si 4.01 = 0 (paso 35). */
    protected void habilitar(JComponent c, boolean habilitado) {
        c.setEnabled(habilitado);
        if (!habilitado) {
            limpiar(c);
        }
    }

    private static void limpiar(JComponent c) {
        if (c instanceof JTextField t) t.setText("");
        else if (c instanceof JTextArea a) a.setText("");
        else if (c instanceof JComboBox<?> b) b.setSelectedIndex(0);
    }

    private static JTextArea area(int maximo) {
        JTextArea a = new JTextArea(3, 40);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        ((AbstractDocument) a.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String s, AttributeSet at) throws BadLocationException {
                replace(fb, offset, 0, s, at);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String s, AttributeSet at)
                    throws BadLocationException {
                int libre = maximo - (fb.getDocument().getLength() - length);
                if (s != null && libre > 0) {
                    fb.replace(offset, length, s.length() > libre ? s.substring(0, libre) : s, at);
                }
            }
        });
        return a;
    }

    /** Cuando un número cambia, ejecuta {@code accion} (p. ej. habilitar los campos de un cultivo). */
    protected static void alCambiar(JTextField campo, Runnable accion) {
        campo.getDocument().addDocumentListener(cambio(accion));
    }

    private static DocumentListener cambio(Runnable accion) {
        return new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { accion.run(); }
            public void removeUpdate(DocumentEvent e) { accion.run(); }
            public void changedUpdate(DocumentEvent e) { accion.run(); }
        };
    }

    /** ¿El número escrito es exactamente cero? Vacío o inválido no cuenta como cero. */
    protected static boolean esCero(JTextField campo) {
        BigDecimal d = Formato.decimal(campo.getText(), 2);
        return d != null && d.signum() == 0;
    }

    // ------------------------------------------------------------------ registro (pasos 48 a 61)

    private Map<String, String> valores() {
        Map<String, String> v = new HashMap<>();
        entradas.forEach((id, c) -> {
            if (c instanceof JTextField t) v.put(id, t.getText());
            else if (c instanceof JTextArea a) v.put(id, a.getText());
            else if (c instanceof JComboBox<?> b) v.put(id, b.getSelectedItem() == null ? "" : b.getSelectedItem().toString());
        });
        v.put(CtrlRegistrarParte.idObservaciones(h.categoria()), observaciones.getText());
        return v;
    }

    private Map<String, List<String[]>> filasDeTablas() {
        Map<String, List<String[]>> m = new HashMap<>();
        tablas.forEach((id, t) -> m.put(id, t.filas()));
        return m;
    }

    private void registrarParte() {
        CtrlRegistrarParte.Formulario r = ctrl.validar(h.categoria(), valores(), filasDeTablas());
        form.mostrar(r.errores());
        if (r.errores().hay()) {                                                           // CA-06, estado 2
            mostrarAviso(banner, "No se registró el parte: corrija los campos marcados en rojo.", true);
            return;
        }
        mostrarAviso(banner, null, false);
        if (!r.reglas().isEmpty()) {                                                       // CA-07 a CA-11
            Dialogos.texto(this, CtrlRegistrarParte.venReglas(h.categoria()), "Error", String.join("\n", r.reglas()),
                    new String[] {"Aceptar"});
            return;
        }
        String falta = CtrlRegistrarParte.documentoFaltante(h.categoria(), r.detalle(), adjuntos.adjuntos());
        if (falta != null) {                                                               // CA-12 (V-06)
            Dialogos.texto(this, "VEN-01-08", "Error", falta, new String[] {"Aceptar"});
            return;
        }
        if (!origen.comprobarYSeguir(h)) {                                                 // paso 52
            return;
        }
        List<String> avisos = CtrlRegistrarParte.advertencias(h.categoria(), r.detalle(), r.renglones());
        if (!avisos.isEmpty() && Dialogos.ven(this, "VEN-01-09", "MSG-01-28",               // CA-13
                new String[] {"Registrar de todos modos", "Revisar datos"}, "lista", "\n• " + String.join("\n• ", avisos)) != 0) {
            return;
        }
        ParteNuevo parte = new ParteNuevo(h, r.detalle(), r.renglones(), adjuntos.adjuntos(), r.observaciones());
        CtrlRegistrarParte.Registrado g;
        try {
            g = ctrl.registrar(parte, avisos);
        } catch (ErrorSistema e) {
            Dialogos.aceptar(this, "VEN-01-11", "MSG-01-31", "id de error", e.codigo());   // CA-15
            return;
        }
        switch (g.estado()) {
            case ENTIDAD_INACTIVA -> Dialogos.aceptar(this, "VEN-01-10", "MSG-01-35");
            case DUPLICADO -> {
                Dialogos.aceptar(this, "VEN-01-02", "MSG-01-07", CtrlRegistrarParte.datosDuplicado(h, g.numeroExistente()));
                origen.volverAqui();
            }
            case LISTO -> ventana.mostrar(new Pnt0107Comprobante(ventana, g));
        }
    }
}
