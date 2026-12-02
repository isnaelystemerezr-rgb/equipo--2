package alimentoanimal.interfaz.informe;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlConvertirBalances;
import alimentoanimal.control.CtrlElaborarInforme;
import alimentoanimal.entidad.Parte;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.partes.Pnt1201ResultadoValidacion;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.BoxLayout;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** PNT-14-02 Partes y cobertura (CUS-14, pasos 12 a 30). */
class Pnt1402PartesCobertura extends PasoInforme {

    private static final DateTimeFormatter MES_ANIO = DateTimeFormatter.ofPattern("MM/uuuu");

    private final Formulario form = new Formulario();
    private final JLabel aviso = aviso("2.00"), nota = aviso("2.00b");
    private final DefaultTableModel modelo;
    private final JButton continuar = boton("2.03", "Continuar a balances", true);
    private boolean cargando;

    Pnt1402PartesCobertura(VentanaPrincipal ventana, CtrlElaborarInforme ctrl, CtrlElaborarInforme.Borrador b, String avisoInicial) {
        super(ventana, ctrl, b);
        modelo = new DefaultTableModel(new String[] {"Incluir", "Entidad", "Categoría", "Período", "Registro"}, 0) {
            @Override
            public Class<?> getColumnClass(int c) {
                return c == 0 ? Boolean.class : String.class;
            }

            @Override
            public boolean isCellEditable(int f, int c) {
                return c == 0;
            }
        };
        cargando = true;
        for (Parte p : b.verificados) {
            modelo.addRow(new Object[] {b.incluidos.contains(p.id()), p.codigoEntidad() + " – " + p.entidad(), p.categoria().nombre,
                    MES_ANIO.format(p.periodo()), p.numero()});
        }
        cargando = false;
        modelo.addTableModelListener(e -> alMarcar(e.getFirstRow()));
        JTable tabla = new JTable(modelo);
        tabla.setRowHeight(24);
        int[] anchos = {60, 260, 200, 80, 140};
        for (int i = 0; i < anchos.length; i++) tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        JScrollPane s = new JScrollPane(tabla);
        s.setPreferredSize(new Dimension(760, 24 * Math.min(Math.max(b.verificados.size(), 3), 10) + 28));
        form.agregar("2.01", "Partes «Verificado» del período " + b.informe.anioInicio() + "–" + b.hasta(), tabla, s);
        JList<String> cobertura = new JList<>(b.cobertura.toArray(new String[0]));
        cobertura.setVisibleRowCount(Math.min(Math.max(b.cobertura.size(), 1), 6));
        form.agregar("2.02", "Cobertura faltante", cobertura, new JScrollPane(cobertura));

        continuar.addActionListener(e -> continuar());
        JButton guardar = boton("2.04", "Guardar borrador", false);
        guardar.addActionListener(e -> guardar(true));
        JButton salir = boton("2.05", "Salir", false);
        salir.addActionListener(e -> salir());
        JPanel avisos = new JPanel();
        avisos.setLayout(new BoxLayout(avisos, BoxLayout.Y_AXIS));
        avisos.add(aviso);
        avisos.add(nota);
        add(avisos, BorderLayout.NORTH);
        add(arriba(form), BorderLayout.CENTER);
        add(botonera(continuar, guardar, salir), BorderLayout.SOUTH);

        if (avisoInicial != null) mostrarAviso(nota, avisoInicial, false);                     // MSG-14-03
        if (b.verificados.isEmpty()) {                                                          // paso 13
            mostrarAviso(aviso, Mensajes.texto("MSG-14-04"), true);
            continuar.setEnabled(false);
            guardar.setEnabled(false);
        } else if (!b.cobertura.isEmpty()) {                                                    // paso 18
            mostrarAviso(aviso, Mensajes.texto("MSG-14-05", "n", CtrlElaborarInforme.entidadesFaltantes(b),
                    "lista de entidad – categoría", String.join("; ", b.cobertura)), false);
        }
    }

    /** Pasos 20 a 22: con tablas ya calculadas, VEN-14-03 antes de cambiar los partes incluidos. */
    private void alMarcar(int fila) {
        if (cargando || fila < 0) return;
        Parte p = b.verificados.get(fila);
        boolean marcado = Boolean.TRUE.equals(modelo.getValueAt(fila, 0));
        if (b.resultado != null) {
            if (Dialogos.ven(this, "VEN-14-03", "MSG-14-21", new String[] {"Continuar", "Cancelar"}) != 0) {
                cargando = true;
                modelo.setValueAt(!marcado, fila, 0);
                cargando = false;
                return;
            }
            b.resultado = null;                                                                  // borra tablas y 4.03
            b.ugmVacuno = null;
            b.ugmMenor = null;
        }
        if (marcado) b.incluidos.add(p.id());
        else b.incluidos.remove(p.id());
        b.cambios = true;
        form.limpiar("2.01");
    }

    /** Pasos 23 a 27: CUS-12 consolidado y, si se supera, CUS-13. */
    private void continuar() {
        if (b.incluidos.isEmpty()) {
            form.marcar("2.01", Mensajes.texto("MSG-14-06"));
            return;
        }
        validarYCalcular(ventana, this, ctrl, b);
    }

    /** También lo usa «Recalcular» (3.04): PNT-12-01 y, con «cumple», PNT-14-03 con las tablas nuevas. */
    static void validarYCalcular(VentanaPrincipal ventana, PasoInforme desde, CtrlElaborarInforme ctrl, CtrlElaborarInforme.Borrador b) {
        Pnt1201ResultadoValidacion.validarConsolidado(ventana, desde, b.partesIncluidos(), b.informe.anioInicio(), b.hasta(),
                (r, discrepancias) -> {
                    if (r != Pnt1201ResultadoValidacion.Resultado.CUMPLE) return;               // se queda en la pantalla
                    CtrlConvertirBalances.Resultado res = desde.conReintento("VEN-14-09", "MSG-14-23", () -> ctrl.calcular(b));
                    if (res == null) return;
                    b.cambios = true;
                    ventana.mostrar(new Pnt1403Balances(ventana, ctrl, b));
                });
    }

    @Override
    public String titulo() {
        return "PNT-14-02 Partes y cobertura · Informe " + b.informe.periodo();
    }
}
