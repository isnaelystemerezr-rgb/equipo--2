package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlAjustarParte;
import alimentoanimal.control.Errores;
import alimentoanimal.control.SuperficiesParte;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.OrdenInspeccion;
import alimentoanimal.entidad.Parcela;
import alimentoanimal.interfaz.comun.AreaTexto;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.PanelDesplazable;
import alimentoanimal.interfaz.comun.Pantalla;
import alimentoanimal.interfaz.comun.Tabla;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * PNT-11-02 Ajuste del parte según acta (CUS-11, pasos 14 a 46). El acta queda reservada para el usuario
 * mientras la pantalla está abierta; al salir por cualquier camino la reserva se libera ({@link #alCerrar()}).
 */
class Pnt1102AjustarParte extends Pantalla {

    private static final DateTimeFormatter MES_ANIO = DateTimeFormatter.ofPattern("MM/uuuu");

    private final CtrlAjustarParte ctrl;
    private final CtrlAjustarParte.Apertura apertura;
    private final OrdenInspeccion orden;
    private final Pnt1101ActasPendientes lista;
    private final Formulario form = new Formulario();
    private final String propuesta;
    private final AreaTexto justificacion = new AreaTexto(null, 3, 300);
    private final JButton aplicar = boton("2.05", "Aplicar ajuste", true);

    Pnt1102AjustarParte(VentanaPrincipal ventana, CtrlAjustarParte ctrl, CtrlAjustarParte.Apertura apertura,
                        Pnt1101ActasPendientes lista) {
        super(ventana);
        this.ctrl = ctrl;
        this.apertura = apertura;
        this.orden = apertura.orden();
        this.lista = lista;
        this.propuesta = CtrlAjustarParte.justificacionPropuesta(orden);
        CtrlAjustarParte.Calculo k = apertura.calculo();

        form.agregar("2.01", "Datos del acta y del parte", datos());
        Tabla cambios = new Tabla("Parcela", "Cultivo o uso", "Declarada (ha)", "Medida (ha)", "Diferencia (ha)");
        List<Object[]> filas = new ArrayList<>();
        for (Parcela p : k.parcelas()) {
            filas.add(new Object[] {p.nombre(), SuperficiesParte.cultivo(orden.parte().categoria(), p.cultivo()).nombre(),
                    Formato.decimal(p.declarada(), 2), Formato.decimal(p.medida(), 2), Formato.decimal(p.diferencia(), 2)});
        }
        cambios.filas(filas);
        derecha(cambios, 2, 3, 4);
        form.agregar("2.02", "Cambios por parcela", cambios, tablaConAlto(cambios, filas.size()));
        Tabla cultivos = new Tabla("Cultivo o uso", "Antes (ha)", "Después (ha)");
        List<Object[]> porCultivo = new ArrayList<>();
        for (CtrlAjustarParte.Fila f : k.filas()) {
            porCultivo.add(new Object[] {f.cultivo().nombre(), Formato.decimal(f.antes(), 2), Formato.decimal(f.despues(), 2)});
        }
        porCultivo.add(new Object[] {"Total del parte", Formato.decimal(k.totalAntes(), 2), Formato.decimal(k.totalDespues(), 2)});
        cultivos.filas(porCultivo);
        derecha(cultivos, 1, 2);
        form.agregar("2.03", "Superficie por cultivo: antes y después", cultivos, tablaConAlto(cultivos, porCultivo.size()));
        justificacion.setText(propuesta);
        justificacion.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { form.limpiar("2.04"); }
            public void removeUpdate(DocumentEvent e) { form.limpiar("2.04"); }
            public void changedUpdate(DocumentEvent e) { form.limpiar("2.04"); }
        });
        justificacion.addFocusListener(new FocusAdapter() {                                  // pasos 19-20
            @Override
            public void focusLost(FocusEvent e) {
                form.mostrar(CtrlAjustarParte.validar(justificacion.getText()));
            }
        });
        form.agregar("2.04", "Justificación del ajuste", justificacion, justificacion.conContador());

        JPanel avisos = new JPanel();                                                        // pasos 15-16
        avisos.setLayout(new BoxLayout(avisos, BoxLayout.Y_AXIS));
        if (orden.acta().seNego()) {
            avisos.add(advertencia(Mensajes.texto("MSG-11-04")));                            // CA-03, estado 2
        }
        BigDecimal cambio = k.cambioPct();
        if (cambio != null && cambio.compareTo(ctrl.toleranciaMayor()) > 0) {                // CA-05, estado 4
            avisos.add(advertencia(Mensajes.texto("MSG-11-14", "antes", Formato.decimal(k.totalAntes(), 2),
                    "después", Formato.decimal(k.totalDespues(), 2), "x", Formato.decimal(cambio, 2))));
        }
        aplicar.addActionListener(e -> aplicar());
        JButton cancelar = boton("2.06", "Cancelar", false);
        cancelar.addActionListener(e -> {                                                    // pasos 44-46
            if (puedeSalir()) volverALista(false);
        });
        JScrollPane scroll = new JScrollPane(new PanelDesplazable(form));
        scroll.setBorder(BorderFactory.createEmptyBorder());
        add(avisos, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(botonera(aplicar, cancelar), BorderLayout.SOUTH);
    }

    private static JLabel advertencia(String texto) {
        JLabel l = new JLabel(Dialogos.html(texto).replace("width:360px", "width:900px"));
        l.setForeground(Pnt0101DatosParte.AMBAR);
        return l;
    }

    private static void derecha(Tabla t, int... columnas) {
        DefaultTableCellRenderer r = new DefaultTableCellRenderer();
        r.setHorizontalAlignment(DefaultTableCellRenderer.RIGHT);
        for (int c : columnas) t.getColumnModel().getColumn(c).setCellRenderer(r);
    }

    private static JScrollPane tablaConAlto(Tabla t, int filas) {
        JScrollPane s = new JScrollPane(t);
        s.setPreferredSize(new Dimension(620, 24 * Math.min(Math.max(filas, 2), 8) + 28));
        return s;
    }

    private JPanel datos() {
        String[] t = {"Acta", "Orden", "Parte", "Entidad", "Categoría y período", "Firma del representante"};
        String[] v = {orden.acta().numero(), orden.numero(), orden.parte().numero(),
                orden.parte().codigoEntidad() + " – " + orden.parte().entidad(),
                orden.parte().categoria().nombre + " · " + MES_ANIO.format(orden.parte().periodo()),
                Listas.texto(Listas.FIRMAS, orden.acta().firma())};
        JPanel p = new JPanel(new GridLayout(2, t.length, 10, 2));
        for (String x : t) {
            JLabel l = new JLabel(x);
            l.setFont(l.getFont().deriveFont(Font.PLAIN, 11f));
            p.add(l);
        }
        for (String x : v) {
            JTextField f = new JTextField(x, 6);
            f.setEditable(false);
            f.setCaretPosition(0);
            p.add(f);
        }
        return p;
    }

    /** Pasos 21 a 39. */
    private void aplicar() {
        Errores e = CtrlAjustarParte.validar(justificacion.getText());
        form.mostrar(e);                                                                      // CA-04, estado 3
        if (e.hay()) {
            return;
        }
        String numero = orden.parte().numero();
        if (Dialogos.ven(this, "VEN-11-01", "MSG-11-06", new String[] {"Sí, aplicar ajuste", "No"}, "número", numero) != 0) {
            return;                                                                           // pasos 24-25
        }
        CtrlAjustarParte.Ajustado r = conReintento("VEN-11-07", "MSG-11-11", () -> ctrl.aplicar(apertura, justificacion.getText()));
        if (r == null) {
            return;                                                                           // CA-09: sin cambios
        }
        if (r.estadoActual() != null) {                                                      // CA-02
            Dialogos.aceptar(this, "VEN-11-05", "MSG-11-03", "acta", orden.acta().numero(), "estado", r.estadoActual());
            volverALista(true);
            return;
        }
        if (!r.discrepancias().isEmpty()) {                                                  // paso 30, CA-06
            Dialogos.aceptar(this, "VEN-11-03", "MSG-11-07", "lista de discrepancias", String.join("; ", r.discrepancias()));
            return;
        }
        alCerrar();                                                                           // paso 33: libera la reserva
        Dialogos.aceptar(this, "VEN-11-02", r.deOficio() ? "MSG-11-09" : "MSG-11-08", "número", numero);   // paso 37
        volverALista(true);                                                                   // pasos 38-39
    }

    private void volverALista(boolean recargar) {
        alCerrar();
        if (recargar) lista.recargar();
        ventana.mostrar(lista);
    }

    /** Pasos 45-46 (CA-07). */
    @Override
    public boolean puedeSalir() {
        return justificacion.getText().equals(propuesta)
                || Dialogos.ven(this, "VEN-11-04", "MSG-11-10", new String[] {"Salir", "Seguir"}) == 0;
    }

    @Override
    public Pantalla llamador() {
        return lista;
    }

    @Override
    public void alCerrar() {
        apertura.reserva().close();
    }

    @Override
    public String cus() {
        return "11";
    }

    @Override
    public String titulo() {
        return "Ajuste del parte según acta — " + orden.acta().numero();
    }

    @Override
    public JButton botonPorDefecto() {
        return aplicar;
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-11-06", "MSG-11-12", "Ir a inicio de sesión"};
    }
}
