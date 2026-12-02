package alimentoanimal.interfaz.partes;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlControlarObjeciones.Apertura;
import alimentoanimal.control.CtrlControlarObjeciones.Cambio;
import alimentoanimal.control.CtrlRegistrarIncumplimiento;
import alimentoanimal.control.Errores;
import alimentoanimal.entidad.ParteObjetado;
import alimentoanimal.interfaz.comun.AreaTexto;
import alimentoanimal.interfaz.comun.Archivos;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.Pantalla;
import alimentoanimal.interfaz.comun.Tabla;

import javax.swing.JButton;
import javax.swing.JScrollPane;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;

/**
 * PNT-07-01 Registrar incumplimiento (CUS-07). Las objeciones quedan reservadas para el usuario mientras la
 * pantalla está abierta; al salir por cualquier camino la reserva se libera ({@link #alCerrar()}).
 */
class Pnt0701RegistrarIncumplimiento extends Pantalla {

    /** Pasos 1 a 5. */
    static void abrir(VentanaPrincipal ventana, Pnt0601ObjecionesVencidas lista, List<ParteObjetado> seleccion) {
        if (!CtrlRegistrarIncumplimiento.tienePermiso("Registrar incumplimiento")) {         // CA-06
            Dialogos.aceptar(ventana, "VEN-07-07", "MSG-07-07");
            ventana.menu();
            return;
        }
        CtrlRegistrarIncumplimiento ctrl = new CtrlRegistrarIncumplimiento();
        Apertura a = lista.conReintento("VEN-07-05", "MSG-07-05", () -> ctrl.abrir(seleccion));
        if (a == null) {
            return;
        }
        if (a.cambio() != null) {                                                             // paso 3, CA-02
            avisarCambio(lista, a.cambio());
            lista.recargar();
            return;
        }
        ventana.mostrar(new Pnt0701RegistrarIncumplimiento(ventana, ctrl, a, lista));
    }

    private static void avisarCambio(java.awt.Component padre, Cambio c) {
        Dialogos.aceptar(padre, "VEN-07-03", "MSG-07-02", "número", c.parte().parte().numero(), "estado", c.estado());
    }

    private final CtrlRegistrarIncumplimiento ctrl;
    private final Apertura apertura;
    private final Pnt0601ObjecionesVencidas lista;
    private final Formulario form = new Formulario();
    private final AreaTexto observacion = new AreaTexto("Describa la situación", 4, 500);
    private final JButton registrar = boton("1.03", "Registrar", true);

    private Pnt0701RegistrarIncumplimiento(VentanaPrincipal ventana, CtrlRegistrarIncumplimiento ctrl, Apertura apertura,
                                           Pnt0601ObjecionesVencidas lista) {
        super(ventana);
        this.ctrl = ctrl;
        this.apertura = apertura;
        this.lista = lista;

        Tabla partes = new Tabla("Entidad", "Parte", "Fecha límite");
        partes.setName("1.01");
        partes.anchos(320, 160, 140);
        List<Object[]> filas = new ArrayList<>();
        for (ParteObjetado x : apertura.partes()) {
            filas.add(new Object[] {x.parte().codigoEntidad() + " – " + x.parte().entidad(), x.parte().numero(),
                    Formato.fechaHora(x.objecion().fechaLimite())});
        }
        partes.filas(filas);
        partes.setRowSelectionAllowed(false);
        partes.setFocusable(false);
        JScrollPane sPartes = new JScrollPane(partes);
        sPartes.setPreferredSize(new Dimension(620, 24 * Math.min(Math.max(filas.size(), 2), 8) + 28));
        form.agregar("1.01", "Partes incluidos", partes, sPartes);
        observacion.getDocument().addDocumentListener(new DocumentListener() {                // paso 7: no valida aún
            public void insertUpdate(DocumentEvent e) { form.limpiar("1.02"); }
            public void removeUpdate(DocumentEvent e) { form.limpiar("1.02"); }
            public void changedUpdate(DocumentEvent e) { form.limpiar("1.02"); }
        });
        form.agregar("1.02", "Observación (20 a 500 caracteres)", observacion, observacion.conContador());

        registrar.addActionListener(e -> registrar());
        JButton cancelar = boton("1.04", "Cancelar", false);
        cancelar.addActionListener(e -> {                                                     // pasos 27-29
            if (puedeSalir()) volverALista(false);
        });
        add(arriba(form), BorderLayout.CENTER);
        add(botonera(registrar, cancelar), BorderLayout.SOUTH);
    }

    /** Pasos 8 a 26. */
    private void registrar() {
        Errores e = CtrlRegistrarIncumplimiento.validar(observacion.getText());
        form.mostrar(e);                                                                      // CA-01, estado 2
        if (e.hay()) {
            return;
        }
        int n = apertura.partes().size();
        if (Dialogos.ven(this, "VEN-07-01", "MSG-07-03", new String[] {"Sí, registrar", "No"}, "n", n) != 0) {
            return;                                                                           // pasos 11-12
        }
        String obs = observacion.getText();
        CtrlRegistrarIncumplimiento.Registrado r = conReintento("VEN-07-05", "MSG-07-05",
                () -> ctrl.registrar(apertura.partes(), obs));
        if (r == null) {
            return;                                                                           // CA-04: conserva lo escrito
        }
        if (r.cambio() != null) {                                                             // paso 14, CA-02
            avisarCambio(this, r.cambio());
            volverALista(true);
            return;
        }
        alCerrar();                                                                           // paso 18: libera la reserva
        if (Dialogos.ven(this, "VEN-07-02", "MSG-07-04", new String[] {"Descargar aviso", "Aceptar"},
                "n", r.partes(), "número de aviso", r.aviso()) == 0) {
            Archivos.guardar(this, r.archivo(), r.pdf());                                     // pasos 23-24
        }
        volverALista(true);                                                                   // pasos 25-26
    }

    private void volverALista(boolean recargar) {
        alCerrar();
        if (recargar) lista.recargar();
        ventana.mostrar(lista);
    }

    /** Pasos 28-29 (CA-03). */
    @Override
    public boolean puedeSalir() {
        return Formato.texto(observacion.getText()).isEmpty()
                || Dialogos.ven(this, "VEN-07-04", "MSG-07-08", new String[] {"Salir", "Seguir editando"}) == 0;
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
        return "07";
    }

    @Override
    public String titulo() {
        return "Registrar incumplimiento de rectificación";
    }

    @Override
    public JButton botonPorDefecto() {
        return registrar;
    }

    @Override
    public String[] sesionExpirada() {
        return new String[] {"VEN-07-06", "MSG-07-06", "Ir a inicio de sesión"};
    }
}
