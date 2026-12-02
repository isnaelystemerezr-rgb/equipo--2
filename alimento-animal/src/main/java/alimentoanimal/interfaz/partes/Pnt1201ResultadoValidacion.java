package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlValidarDatos;
import alimentoanimal.entidad.Parte;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Pantalla;
import alimentoanimal.interfaz.comun.Tabla;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;

/**
 * PNT-12-01 Resultado de la validación (CUS-12). No tiene opción de menú: la abre CUS-02 al confirmar
 * «Verificado» (ámbito parte) y CUS-14 al pasar a los balances (ámbito consolidado). Devuelve «cumple», «no cumple» o «cancelado» al llamador y vuelve a su
 * pantalla, que sigue abierta con lo que el usuario marcó. No modifica ningún dato.
 */
public class Pnt1201ResultadoValidacion extends Pantalla {

    public enum Resultado { CUMPLE, NO_CUMPLE, CANCELADO }

    /** Lo que recibe el llamador al volver. */
    public interface Retorno {
        void alVolver(Resultado resultado, List<String> discrepancias);
    }

    /**
     * Pasos 1 a 21: comprueba el rol (V-G), evalúa las reglas y despliega la pantalla. Si falta un
     * parámetro (CA-02) o el usuario cancela tras un error (CA-06), vuelve al llamador sin resultado.
     */
    static void validar(VentanaPrincipal ventana, Pantalla llamador, Parte parte, Retorno retorno) {
        if (!CtrlValidarDatos.tienePermisoParte("Validar datos (CUS-12) desde Verificar parte primario")) {
            Dialogos.aceptar(ventana, "VEN-12-06", "MSG-12-14");                         // CA-08
            ventana.menu();
            return;
        }
        CtrlValidarDatos ctrl = new CtrlValidarDatos();
        CtrlValidarDatos.Validacion v = llamador.conReintento("VEN-12-04", "MSG-12-12", () -> ctrl.validarParte(parte));
        if (v == null) {
            retorno.alVolver(Resultado.CANCELADO, List.of());                            // CA-06
            return;
        }
        Pnt1201ResultadoValidacion p = new Pnt1201ResultadoValidacion(ventana, llamador, v, retorno);
        ventana.mostrar(p);
        SwingUtilities.invokeLater(p::avisar);
    }

    /** Ámbito «consolidado» (CUS-14 paso 24): los partes incluidos en el informe y el período. */
    public static void validarConsolidado(VentanaPrincipal ventana, Pantalla llamador, List<Parte> incluidos, int desde,
                                          int hasta, Retorno retorno) {
        if (!CtrlValidarDatos.tienePermisoConsolidado("Validar datos (CUS-12) desde Elaborar informe provincial")) {
            Dialogos.aceptar(ventana, "VEN-12-06", "MSG-12-14");                         // CA-08
            ventana.menu();
            return;
        }
        CtrlValidarDatos ctrl = new CtrlValidarDatos();
        CtrlValidarDatos.Validacion v = llamador.conReintento("VEN-12-04", "MSG-12-12",
                () -> ctrl.validarConsolidado(incluidos, desde, hasta));
        if (v == null) {
            retorno.alVolver(Resultado.CANCELADO, List.of());
            return;
        }
        Pnt1201ResultadoValidacion p = new Pnt1201ResultadoValidacion(ventana, llamador, v, retorno);
        ventana.mostrar(p);
        SwingUtilities.invokeLater(p::avisar);
    }

    private final Pantalla llamador;
    private final CtrlValidarDatos.Validacion v;
    private final Retorno retorno;
    private final JButton continuar = boton("1.04", "Continuar", true);

    private Pnt1201ResultadoValidacion(VentanaPrincipal ventana, Pantalla llamador, CtrlValidarDatos.Validacion v,
                                       Retorno retorno) {
        super(ventana);
        this.llamador = llamador;
        this.v = v;
        this.retorno = retorno;

        Formulario form = new Formulario();
        JTextField ambito = new JTextField(v.ambito() + (v.parametro() == null ? " · " + v.evaluadas() + " reglas evaluadas" : ""));
        ambito.setEditable(false);
        form.agregar("1.01", "Ámbito", ambito);

        Tabla tabla = new Tabla("Regla", "Valor esperado", "Valor calculado", "Resultado");
        tabla.anchos(250, 200, 320, 90);
        List<Object[]> filas = new ArrayList<>();
        for (CtrlValidarDatos.Comprobacion c : v.filas()) {
            filas.add(new Object[] {c.regla() + " " + c.nombre(), c.esperado(), c.calculado(), c.resultado()});
        }
        tabla.filas(filas);
        tabla.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object valor, boolean sel, boolean foco, int f, int c) {
                Component r = super.getTableCellRendererComponent(t, valor, sel, foco, f, c);
                r.setForeground("No cumple".equals(valor) ? Formulario.ROJO                 // estado 2
                        : "Cumple".equals(valor) ? Pnt0101DatosParte.VERDE : t.getForeground());
                return r;
            }
        });
        JScrollPane s = new JScrollPane(tabla);
        s.setPreferredSize(new Dimension(860, 24 * 6 + 28));
        form.agregar("1.02", "Lista de comprobaciones", tabla, s);

        int n = v.discrepancias();
        JLabel global = new JLabel(v.parametro() != null ? "Validación cancelada" : n == 0 ? "Sin discrepancias" : n + " discrepancias");
        global.setFont(global.getFont().deriveFont(Font.BOLD));
        global.setForeground(n == 0 && v.parametro() == null ? Pnt0101DatosParte.VERDE : Formulario.ROJO);
        form.agregar("1.03", "Estado global", global);

        JLabel aviso = aviso("1.00");
        if (v.parametro() != null) {
            mostrarAviso(aviso, v.parametro(), true);                                    // estado 3
        } else if (n == 0) {
            mostrarAviso(aviso, Mensajes.texto("MSG-12-01"), false);                    // estado 1
            aviso.setForeground(Pnt0101DatosParte.VERDE);
        } else {
            mostrarAviso(aviso, Mensajes.texto("MSG-12-02", "n", n), true);             // estado 2
        }
        continuar.setEnabled(v.parametro() == null && n == 0);
        continuar.addActionListener(e -> volver(Resultado.CUMPLE));                      // paso 27
        JButton volver = boton("1.05", "Volver", false);
        volver.addActionListener(e -> volver(v.parametro() == null && n > 0 ? Resultado.NO_CUMPLE : Resultado.CANCELADO));

        add(aviso, BorderLayout.NORTH);
        add(arriba(form), BorderLayout.CENTER);
        add(botonera(continuar, volver), BorderLayout.SOUTH);
    }

    /** Pasos 5 y 21: VEN-12-02 si falta un parámetro (y vuelve); VEN-12-01 con la lista de discrepancias. */
    private void avisar() {
        if (v.parametro() != null) {
            Dialogos.texto(this, "VEN-12-02", "Error", v.parametro(), new String[] {"Aceptar"});
            volver(Resultado.CANCELADO);
        } else if (v.discrepancias() > 0) {
            Dialogos.texto(this, "VEN-12-01", "Error", Mensajes.texto("MSG-12-02", "n", v.discrepancias())
                    + "\n\n" + String.join("\n", v.mensajes()), new String[] {"Aceptar"});
        }
    }

    /** Pasos 25 y 27: vuelve a la pantalla del llamador con el resultado. */
    private void volver(Resultado r) {
        ventana.mostrar(llamador);
        retorno.alVolver(r, v.mensajes());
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
    public boolean puedeSalir() {
        return llamador.puedeSalir();
    }

    @Override
    public String cus() {
        return "12";
    }

    @Override
    public String titulo() {
        return "Validar datos — Resultado de la validación";
    }

    @Override
    public JButton botonPorDefecto() {
        return continuar;
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-12-05", "MSG-12-13", "Ir a inicio de sesión"};
    }
}
