package alimentoanimal.interfaz.informe;

import alimentoanimal.app.Sesion;
import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlElaborarInforme;
import alimentoanimal.entidad.Informe;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.interfaz.comun.Pantalla;
import alimentoanimal.interfaz.comun.Tabla;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

/** PNT-14-01 Informe provincial de planificación (CUS-14, pasos 1 a 11). */
public class Pnt1401Informes extends Pantalla {

    /** Paso 2: rol Coordinador (MSG-14-25); paso 3: informes existentes. */
    public static void abrir(VentanaPrincipal ventana, String opcion) {
        if (opcion != null && !CtrlElaborarInforme.tienePermiso(opcion)) {
            Dialogos.aceptar(ventana, "VEN-14-08", "MSG-14-25");
            ventana.menu();
            return;
        }
        Pnt1401Informes p = new Pnt1401Informes(ventana, new CtrlElaborarInforme());
        if (p.recargar()) ventana.mostrar(p);
        else ventana.menu();
    }

    private final CtrlElaborarInforme ctrl;
    private final Formulario form = new Formulario();
    private final JLabel aviso = aviso("1.00");
    private final CampoTexto inicio = CampoTexto.numero(4, false), meta = CampoTexto.numero(4, false);
    private final Tabla tabla = new Tabla("Período", "Estado", "N.º", "Última modificación");
    private final JButton abrir = boton("1.05", "Abrir seleccionado", false);
    private List<Informe> informes = new ArrayList<>();

    private Pnt1401Informes(VentanaPrincipal ventana, CtrlElaborarInforme ctrl) {
        super(ventana);
        setLayout(new BorderLayout(0, 8));
        this.ctrl = ctrl;
        inicio.setColumns(6);
        meta.setColumns(6);
        meta.setText(String.valueOf(ctrl.anioMeta()));
        JPanel pInicio = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pInicio.add(inicio);
        JPanel pMeta = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pMeta.add(meta);
        form.agregar("1.01", "Año de inicio (período base)", inicio, pInicio);
        form.agregar("1.02", "Año meta", meta, pMeta);
        inicio.getDocument().addDocumentListener(PasoInforme.alEscribir(() -> form.limpiar("1.01")));
        meta.getDocument().addDocumentListener(PasoInforme.alEscribir(() -> form.limpiar("1.01")));
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.anchos(140, 120, 160, 160);
        tabla.textoVacio("No hay informes provinciales.");
        tabla.getSelectionModel().addListSelectionListener(e -> abrir.setEnabled(tabla.getSelectedRow() >= 0));
        JScrollPane s = new JScrollPane(tabla);
        s.setPreferredSize(new Dimension(620, 180));
        form.agregar("1.03", "Informes existentes", tabla, s);
        JButton nuevo = boton("1.04", "Nuevo informe", true);
        nuevo.addActionListener(e -> nuevo());
        abrir.setEnabled(false);
        abrir.addActionListener(e -> abrirSeleccionado());
        JButton volver = boton("1.06", "Volver", false);
        volver.addActionListener(e -> ventana.menu());
        add(aviso, BorderLayout.NORTH);
        add(arriba(form), BorderLayout.CENTER);
        add(botonera(nuevo, abrir, volver), BorderLayout.SOUTH);
    }

    boolean recargar() {
        List<Informe> l = conReintento("VEN-14-09", "MSG-14-23", ctrl::informes);
        if (l == null) return false;
        informes = l;
        List<Object[]> filas = new ArrayList<>();
        for (Informe i : l) {
            filas.add(new Object[] {i.periodo(), i.estado(), i.numero() == null ? "—" : i.numero(), Formato.fecha(i.fechaElaboracion())});
        }
        tabla.filas(filas);
        return true;
    }

    /** Pasos 7 a 11. */
    private void nuevo() {
        String error = CtrlElaborarInforme.errorPeriodo(inicio.getText(), meta.getText());
        if (error != null) {
            form.marcar("1.01", error);
            return;
        }
        int a = Integer.parseInt(inicio.getText().trim()), m = Integer.parseInt(meta.getText().trim());
        CtrlElaborarInforme.Apertura ap = conReintento("VEN-14-09", "MSG-14-23", () -> ctrl.nuevo(a, m, Sesion.usuario()));
        if (ap == null) return;
        if (ap.cerrado() != null) {                                                            // paso 9
            mostrarAviso(aviso, Mensajes.texto("MSG-14-02", "a", a, "b", m, "número", ap.cerrado().numero()), true);
            return;
        }
        String nota = ap.existente() ? Mensajes.texto("MSG-14-03", "a", a, "b", m, "fecha",
                Formato.fecha(ap.borrador().informe.fechaElaboracion())) : null;
        ventana.mostrar(new Pnt1402PartesCobertura(ventana, ctrl, ap.borrador(), nota));
    }

    /** Paso 6: un borrador se edita; los demás estados se abren en modo consulta. */
    private void abrirSeleccionado() {
        int f = tabla.getSelectedRow();
        if (f < 0) return;
        Informe i = informes.get(f);
        if (!i.editable()) {
            Pnt1403Balances.consultar(ventana, ctrl, i);
            return;
        }
        CtrlElaborarInforme.Borrador b = conReintento("VEN-14-09", "MSG-14-23", () -> ctrl.abrir(i));
        if (b != null) ventana.mostrar(new Pnt1402PartesCobertura(ventana, ctrl, b, null));
    }

    @Override
    public String cus() {
        return "14";
    }

    @Override
    public String titulo() {
        return "PNT-14-01 Informe provincial de planificación";
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-14-08", "MSG-14-24", "Ir a inicio de sesión"};
    }
}
