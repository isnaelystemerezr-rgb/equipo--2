package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlVerificarParte;
import alimentoanimal.control.CtrlVerificarParte.Resultado;
import alimentoanimal.control.Errores;
import alimentoanimal.entidad.Adjunto;
import alimentoanimal.entidad.Parte;
import alimentoanimal.interfaz.comun.Archivos;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Pantalla;
import alimentoanimal.interfaz.comun.PanelDesplazable;
import alimentoanimal.interfaz.comun.Tabla;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * PNT-02-02 Verificación del parte (CUS-02, pasos 13 a 46). El parte queda reservado para el usuario
 * mientras la pantalla está abierta; al salir por cualquier camino (incluida la sesión expirada) la
 * reserva se libera ({@link #alCerrar()}).
 */
class Pnt0202VerificarParte extends Pantalla {

    private final CtrlVerificarParte ctrl;
    private final CtrlVerificarParte.Apertura apertura;
    private final Parte parte;
    private final List<Adjunto> adjuntos;
    private final Pnt0201PartesPendientes lista;
    private final boolean paraObjetar;
    private final Formulario form = new Formulario();
    private final JLabel aviso = aviso("3.00");
    private final JRadioButton[] cumple = new JRadioButton[CtrlVerificarParte.PUNTOS.size()];
    private final JRadioButton[] noCumple = new JRadioButton[CtrlVerificarParte.PUNTOS.size()];
    private final JTextArea observaciones = new JTextArea(3, 40);
    private final JComboBox<Object> resultado = new JComboBox<>();
    private final JButton confirmar = boton("3.07", "Confirmar", true);

    Pnt0202VerificarParte(VentanaPrincipal ventana, CtrlVerificarParte ctrl, CtrlVerificarParte.Apertura apertura,
                          CtrlVerificarParte.Declarado declarado, Pnt0201PartesPendientes lista, boolean paraObjetar) {
        super(ventana);
        this.ctrl = ctrl;
        this.apertura = apertura;
        this.parte = apertura.parte();
        this.adjuntos = declarado.adjuntos();
        this.lista = lista;
        this.paraObjetar = paraObjetar;

        form.agregar("3.01", "Datos del parte", datosDelParte());

        Tabla datos = new Tabla("Dato", "Valor");
        datos.anchos(300, 380);
        datos.filas(new ArrayList<>(declarado.filas().stream().map(f -> (Object[]) f).toList()));
        JScrollPane sDatos = new JScrollPane(datos);
        sDatos.setPreferredSize(new Dimension(500, 24 * Math.min(declarado.filas().size(), 8) + 30));
        form.agregar("3.02", "Datos declarados", datos, sDatos);

        Tabla docs = new Tabla("Tipo de documento", "Archivo", "Tamaño");
        docs.anchos(330, 250, 80);
        List<Object[]> filas = new ArrayList<>();
        for (Adjunto a : adjuntos) {
            filas.add(new Object[] {a.tipo().nombre, a.nombre(), Math.max(1, Math.round(a.tamano() / 1024.0)) + " KB"});
        }
        docs.filas(filas);
        docs.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {                                      // pasos 15-16
                if (e.getClickCount() == 2 && docs.getSelectedRow() >= 0) ver(adjuntos.get(docs.getSelectedRow()));
            }
        });
        JButton ver = new JButton("Ver documento");
        ver.addActionListener(e -> {
            int fila = docs.getSelectedRow();
            if (fila < 0) {
                mostrarAviso(aviso, Mensajes.texto("MSG-02-15"), true);
                return;
            }
            ver(adjuntos.get(fila));
        });
        JPanel pDocs = new JPanel(new BorderLayout(0, 4));
        JScrollPane sDocs = new JScrollPane(docs);
        sDocs.setPreferredSize(new Dimension(500, 24 * Math.max(adjuntos.size(), 2) + 30));
        pDocs.add(sDocs, BorderLayout.CENTER);
        JPanel pVer = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pVer.add(ver);
        pDocs.add(pVer, BorderLayout.SOUTH);
        form.agregar("3.03", "Documentos adjuntos", docs, pDocs);

        form.agregar("3.04", "Lista de comprobación", listaDeComprobacion());
        observaciones.setLineWrap(true);
        observaciones.setWrapStyleWord(true);
        form.agregar("3.05", "Observaciones", observaciones, new JScrollPane(observaciones));
        llenarResultados(false);
        resultado.addActionListener(e -> confirmar.setText(                               // paso 19
                resultado.getSelectedItem() == Resultado.OBJETAR || resultado.getSelectedItem() == Resultado.INSPECCION
                        ? "Continuar" : "Confirmar"));
        form.agregar("3.06", "Resultado", resultado);

        confirmar.addActionListener(e -> confirmar());
        JButton cancelar = boton("3.08", "Cancelar", false);
        cancelar.addActionListener(e -> {
            if (puedeSalir()) volverALista();
        });
        if (parte.fueraDePlazo()) {
            mostrarAviso(aviso, Mensajes.texto("MSG-02-14"), false);                    // paso 14
            aviso.setForeground(Pnt0101DatosParte.AMBAR);
        }
        JScrollPane scroll = new JScrollPane(new PanelDesplazable(form));
        scroll.setBorder(BorderFactory.createEmptyBorder());
        add(aviso, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(botonera(confirmar, cancelar), BorderLayout.SOUTH);
    }

    private JPanel datosDelParte() {
        JPanel p = new JPanel(new GridLayout(2, 6, 10, 2));
        String[] t = {"N.º de registro", "Entidad", "Categoría", "Período", "Fecha de recepción", "Indicador de plazo"};
        String[] v = {parte.numero(), parte.codigoEntidad() + " – " + parte.entidad(), parte.categoria().nombre,
                Pnt0101DatosParte.mesAnio(parte.periodo()), Formato.fecha(parte.fechaRecepcion()),
                parte.fueraDePlazo() ? "FUERA DE PLAZO" : "En plazo"};
        for (String x : t) {
            JLabel l = new JLabel(x);
            l.setFont(l.getFont().deriveFont(Font.PLAIN, 11f));
            p.add(l);
        }
        for (int i = 0; i < v.length; i++) {
            JTextField f = new JTextField(v[i], 10);
            f.setEditable(false);
            f.setCaretPosition(0);
            if (i == 5) {
                f.setForeground(parte.fueraDePlazo() ? Pnt0101DatosParte.AMBAR : Pnt0101DatosParte.VERDE);
                f.setFont(f.getFont().deriveFont(Font.BOLD));
            }
            p.add(f);
        }
        return p;
    }

    /** 3.04: un renglón por punto con Cumple / No cumple, sin marcar. */
    private JPanel listaDeComprobacion() {
        JPanel p = new JPanel(new GridBagLayout());
        for (int i = 0; i < cumple.length; i++) {
            cumple[i] = new JRadioButton("Cumple");
            noCumple[i] = new JRadioButton("No cumple");
            ButtonGroup g = new ButtonGroup();
            g.add(cumple[i]);
            g.add(noCumple[i]);
            cumple[i].addActionListener(e -> alMarcar());
            noCumple[i].addActionListener(e -> alMarcar());
            GridBagConstraints c = new GridBagConstraints();
            c.gridy = i;
            c.anchor = GridBagConstraints.WEST;
            c.weightx = 1;
            c.insets = new Insets(2, 0, 2, 12);
            p.add(new JLabel((i + 1) + ". " + CtrlVerificarParte.PUNTOS.get(i)), c);
            c.weightx = 0;
            p.add(cumple[i], c);
            p.add(noCumple[i], c);
        }
        return p;
    }

    /** Paso 18: con un «No cumple», el resultado se limita a Objetar o Requiere inspección y 3.05 es obligatorio. */
    private void alMarcar() {
        boolean hayNoCumple = false;
        for (JRadioButton b : noCumple) hayNoCumple |= b.isSelected();
        llenarResultados(hayNoCumple);
        form.etiqueta("3.05", hayNoCumple ? "Observaciones (obligatorio)" : "Observaciones");
    }

    private void llenarResultados(boolean soloObjetarOInspeccion) {
        Object actual = resultado.getSelectedItem();
        resultado.removeAllItems();
        if (paraObjetar) {
            // El acceso directo a CUS-03 no debe terminar en verificación ni en inspección.
            resultado.addItem(Resultado.OBJETAR);
            resultado.setSelectedItem(Resultado.OBJETAR);
            resultado.setEnabled(false);
            return;
        }
        resultado.setEnabled(true);
        resultado.addItem("");
        for (Resultado r : Resultado.values()) {
            if (!(soloObjetarOInspeccion && r == Resultado.VERIFICADO)) resultado.addItem(r);
        }
        resultado.setSelectedItem(actual);
        if (resultado.getSelectedItem() == null) resultado.setSelectedIndex(0);
    }

    private Boolean[] puntos() {
        Boolean[] r = new Boolean[cumple.length];
        for (int i = 0; i < r.length; i++) {
            r[i] = cumple[i].isSelected() ? Boolean.TRUE : noCumple[i].isSelected() ? Boolean.FALSE : null;
        }
        return r;
    }

    private void ver(Adjunto a) {
        byte[] contenido = conReintento("VEN-02-06", "MSG-02-11", () -> ctrl.contenido(a));
        if (contenido != null) {
            Archivos.ver(this, a.nombre(), a.extension(), contenido);
        }
    }

    // ------------------------------------------------------------------ confirmar (pasos 20 a 43)

    private void confirmar() {
        Resultado r = resultado.getSelectedItem() instanceof Resultado x ? x : null;
        Errores e = CtrlVerificarParte.validar(puntos(), observaciones.getText(), r);     // VR-01 a VR-03
        form.mostrar(e);
        if (e.hay()) {
            return;
        }
        if (r == Resultado.OBJETAR) {                                                    // paso 25: CUS-03
            Pnt0301SolicitarRectificacion.abrir(ventana, this, parte, lista);
            return;
        }
        if (r == Resultado.INSPECCION) {                                                  // paso 25: CUS-09
            Pnt0901ProgramarInspeccion.abrir(ventana, this, parte, lista);
            return;
        }
        Pnt1201ResultadoValidacion.validar(ventana, this, parte, this::trasValidar);     // paso 27: CUS-12
    }

    /** Pasos 28-29: con discrepancias, estado 4 (MSG-02-07); sin ellas, VEN-02-01. */
    private void trasValidar(Pnt1201ResultadoValidacion.Resultado r, List<String> discrepancias) {
        if (r == Pnt1201ResultadoValidacion.Resultado.NO_CUMPLE) {
            List<String> sinPunto = discrepancias.stream().map(d -> d.endsWith(".") ? d.substring(0, d.length() - 1) : d).toList();
            mostrarAviso(aviso, Mensajes.texto("MSG-02-07", "lista de discrepancias", String.join("; ", sinPunto)), true);
            return;
        }
        if (r == Pnt1201ResultadoValidacion.Resultado.CUMPLE && Dialogos.ven(this, "VEN-02-01", "MSG-02-09",
                new String[] {"Sí, verificar", "No"}, "número", parte.numero()) == 0) {
            guardar();
        }
    }

    /** Pasos 33 a 43. */
    private void guardar() {
        CtrlVerificarParte.Verificado v = conReintento("VEN-02-06", "MSG-02-11",
                () -> ctrl.verificar(parte, observaciones.getText()));
        if (v == null) {
            return;                                                                       // CA-09: conserva las marcas
        }
        if (v.estadoActual() != null) {                                                  // CA-03
            Dialogos.aceptar(this, "VEN-02-04", "MSG-02-03", "número", parte.numero(), "estado", v.estadoActual());
            volverALista();
            return;
        }
        alCerrar();                                                                       // paso 35: libera la reserva
        if (Dialogos.ven(this, "VEN-02-02", "MSG-02-08", new String[] {"Descargar constancia", "Aceptar"},
                "número", parte.numero(), "número de constancia", v.constancia()) == 0) {
            Archivos.guardar(this, v.archivo(), v.pdf());                                 // paso 41
        }
        volverALista();
    }

    private void volverALista() {
        lista.recargar();
        ventana.mostrar(lista);
    }

    @Override
    public void alCerrar() {
        apertura.reserva().close();
    }

    /** Pasos 44-46 (CA-07): con marcas o texto pide confirmar (VEN-02-03). */
    @Override
    public boolean puedeSalir() {
        boolean hayMarcas = !observaciones.getText().isBlank() || (!paraObjetar && resultado.getSelectedIndex() > 0);
        for (Boolean b : puntos()) hayMarcas |= b != null;
        return !hayMarcas || Dialogos.ven(this, "VEN-02-03", "MSG-02-10", new String[] {"Salir", "Seguir verificando"}) == 0;
    }

    @Override
    public String cus() {
        return paraObjetar ? "03" : "02";
    }

    @Override
    public String titulo() {
        return (paraObjetar ? "Solicitar rectificación de datos — " : "Verificar parte primario — ") + parte.numero();
    }

    @Override
    public JButton botonPorDefecto() {
        return confirmar;
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-02-05", "MSG-02-12", "Ir a inicio de sesión"};
    }
}
