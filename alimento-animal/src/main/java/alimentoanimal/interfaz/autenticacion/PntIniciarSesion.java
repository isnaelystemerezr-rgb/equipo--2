package alimentoanimal.interfaz.autenticacion;

import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.control.CtrlAutenticar;
import alimentoanimal.control.CtrlAutenticar.Resultado;
import alimentoanimal.control.CtrlAutenticar.Salida;
import alimentoanimal.control.ErrorSistema;
import alimentoanimal.control.Errores;
import alimentoanimal.entidad.Rol;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Estilo;
import alimentoanimal.interfaz.comun.Formulario;
import alimentoanimal.interfaz.comun.PanelTarjeta;
import alimentoanimal.interfaz.comun.Pantalla;
import alimentoanimal.servicios.DirectorioActivo;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;

/**
 * PNT-32-01 Iniciar sesión — Especialista / PNT-33-01 Iniciar sesión — Coordinador.
 * Campos 2.01-2.04 (Especialista) o 3.01-3.04 (Coordinador).
 */
public class PntIniciarSesion extends Pantalla {

    private final Rol rol;
    private final String p;            // prefijo de los campos: «2» o «3»
    private final CtrlAutenticar ctrl;
    private final Formulario form = new Formulario();
    private final CampoTexto usuario = new CampoTexto("usuario", 200);
    private final JPasswordField contrasena = new JPasswordField(20);
    private final JButton entrar;
    private final JLabel mensaje = aviso("mensaje");

    public PntIniciarSesion(VentanaPrincipal ventana, Rol rol) {
        super(ventana);
        this.rol = rol;
        this.p = rol == Rol.ESPECIALISTA ? "2" : "3";
        this.ctrl = new CtrlAutenticar(rol, DirectorioActivo.deLaInstalacion());

        form.agregar(p + ".01", "Usuario del dominio", usuario);
        form.agregar(p + ".02", "Contraseña", contrasena);
        ((javax.swing.text.AbstractDocument) contrasena.getDocument()).setDocumentFilter(new LimiteContrasena());
        entrar = boton(p + ".03", "Entrar", true);
        entrar.addActionListener(e -> entrar());
        JButton salir = boton(p + ".04", "Salir", false);
        salir.addActionListener(e -> System.exit(0));    // paso 45: cierra sin registrar ningún acceso

        // Tras «cuenta bloqueada» (CA-03) «Entrar» queda deshabilitado hasta que se escriba otro usuario.
        usuario.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { entrar.setEnabled(true); }
            public void removeUpdate(DocumentEvent e) { entrar.setEnabled(true); }
            public void changedUpdate(DocumentEvent e) { entrar.setEnabled(true); }
        });

        // Tarjeta: logo y título, formulario, mensaje del DA y botones; debajo, volver a elegir el acceso.
        JPanel encabezado = new JPanel(new BorderLayout(14, 0));
        encabezado.setOpaque(false);
        ImageIcon logo = Estilo.logo(54);
        if (logo != null) encabezado.add(new JLabel(logo), BorderLayout.WEST);
        JPanel textos = new JPanel(new GridLayout(0, 1, 0, 2));
        textos.setOpaque(false);
        JLabel titulo = new JLabel("Iniciar sesión");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 20f));
        titulo.setForeground(Estilo.VERDE);
        JLabel acceso = new JLabel("Acceso de " + rol.nombre + " · cuenta del Directorio Activo");
        acceso.setForeground(Estilo.TEXTO_SUAVE);
        textos.add(titulo);
        textos.add(acceso);
        encabezado.add(textos, BorderLayout.CENTER);
        encabezado.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Estilo.BORDE), BorderFactory.createEmptyBorder(0, 0, 16, 0)));

        form.setOpaque(false);
        JPanel cuerpo = new JPanel(new BorderLayout(0, 8));
        cuerpo.setOpaque(false);
        cuerpo.setBorder(BorderFactory.createEmptyBorder(18, 0, 0, 0));
        cuerpo.add(form, BorderLayout.NORTH);
        cuerpo.add(mensaje, BorderLayout.CENTER);
        JPanel botones = botonera(entrar, salir);
        botones.setOpaque(false);
        cuerpo.add(botones, BorderLayout.SOUTH);

        PanelTarjeta tarjeta = new PanelTarjeta(new BorderLayout());
        tarjeta.add(encabezado, BorderLayout.NORTH);
        tarjeta.add(cuerpo, BorderLayout.CENTER);
        tarjeta.setPreferredSize(new Dimension(500, tarjeta.getPreferredSize().height + 20));

        JButton otroAcceso = new JButton("← Elegir otro acceso");
        otroAcceso.setName(p + ".otro");
        otroAcceso.setBorderPainted(false);
        otroAcceso.setContentAreaFilled(false);
        otroAcceso.setFocusPainted(false);
        otroAcceso.setForeground(Estilo.VERDE);
        otroAcceso.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        otroAcceso.addActionListener(e -> ventana.irAlAccesoDelSistema());

        JPanel columna = new JPanel(new BorderLayout(0, 8));
        columna.add(tarjeta, BorderLayout.CENTER);
        columna.add(otroAcceso, BorderLayout.SOUTH);
        JPanel centro = new JPanel(new GridBagLayout());
        centro.add(columna);
        add(centro);
    }

    @Override
    public void addNotify() {
        super.addNotify();
        SwingUtilities.invokeLater(usuario::requestFocusInWindow);
    }

    @Override
    public String cus() {
        return rol.cus;
    }

    @Override
    public String titulo() {
        return "Iniciar sesión — " + rol.nombre;
    }

    @Override
    public JButton botonPorDefecto() {
        return entrar;
    }

    /** Pasos 6 a 22. */
    private void entrar() {
        mostrarAviso(mensaje, null, false);
        Errores e = ctrl.validar(usuario.getText(), contrasena.getPassword());
        form.mostrar(e);
        if (e.hay()) {
            return;                                      // CA-01: no consulta al DA
        }
        String u = usuario.getText();
        char[] clave = contrasena.getPassword();
        entrar.setEnabled(false);                        // paso 10: evita envíos repetidos
        new SwingWorker<Salida, Void>() {
            @Override
            protected Salida doInBackground() throws Exception {
                return ctrl.consultar(u, clave);
            }

            @Override
            protected void done() {
                entrar.setEnabled(true);
                try {
                    atender(get());
                } catch (Exception ex) {
                    errorDelSistema(ex);
                }
            }
        }.execute();
    }

    private void atender(Salida s) throws ErrorSistema {
        Resultado r = s.resultado();
        switch (r) {
            case CREDENCIALES_INVALIDAS -> {                    // CA-02
                contrasena.setText("");
                avisar(s.texto());
            }
            case CUENTA_BLOQUEADA -> {                          // CA-03
                entrar.setEnabled(false);
                avisar(s.texto());
            }
            case SIN_GRUPO, DA_NO_DISPONIBLE -> avisar(s.texto());   // CA-04, CA-05
            case CONTRASENA_VENCIDA -> {                        // CA-06: VEN-32-06 / VEN-33-06
                Dialogos.aceptar(this, "VEN-" + rol.cus + "-06", "MSG-" + rol.cus + "-12");
                contrasena.setText("");
            }
            case SESION_EN_OTRO_LUGAR -> {                      // CA-07: VEN-32-05 / VEN-33-05
                int b = Dialogos.ven(this, "VEN-" + rol.cus + "-05", "MSG-" + rol.cus + "-11",
                        new String[] {"Cerrar la otra y continuar", "Cancelar"}, "fecha y hora de inicio", s.texto());
                if (b == 0) {
                    ctrl.abrirSesion(true);
                    ventana.mostrar(new PntMenuPrincipal(ventana, rol));
                }
            }
            case LISTA -> {
                ctrl.abrirSesion(false);
                ventana.mostrar(new PntMenuPrincipal(ventana, rol));
            }
        }
    }

    /** Mensaje del DA en rojo dentro de la tarjeta; los largos (CA-03, CA-04) se parten en varias líneas. */
    private void avisar(String texto) {
        mostrarAviso(mensaje, texto, true);
        if (texto != null && !texto.isEmpty()) {
            mensaje.setText("<html><div style='width:320px'>" + texto.replace("&", "&amp;").replace("<", "&lt;")
                    + "</div></html>");
        }
    }

    /**
     * La especificación no define qué mostrar si falla la base de datos al autenticar (no hay MSG-32-92);
     * se informa el código del error, como en el resto de los casos de uso.
     */
    private void errorDelSistema(Exception ex) {
        Throwable c = ex.getCause() != null ? ex.getCause() : ex;
        String codigo = c instanceof ErrorSistema es ? es.codigo() : "E-" + rol.cus + "00";
        if (!(c instanceof ErrorSistema)) {
            new ErrorSistema(codigo, c);
        }
        JOptionPane.showMessageDialog(this, Dialogos.html(
                "No se pudo completar la operación por un error del sistema (código " + codigo + ")."),
                "Error del sistema", JOptionPane.ERROR_MESSAGE);
    }

    /** VR-02: la contraseña admite hasta 128 caracteres. */
    private static class LimiteContrasena extends javax.swing.text.DocumentFilter {
        @Override
        public void replace(FilterBypass fb, int offset, int length, String s, javax.swing.text.AttributeSet a)
                throws javax.swing.text.BadLocationException {
            int libre = 128 - (fb.getDocument().getLength() - length);
            if (s != null && libre > 0) {
                fb.replace(offset, length, s.length() > libre ? s.substring(0, libre) : s, a);
            }
        }

        @Override
        public void insertString(FilterBypass fb, int offset, String s, javax.swing.text.AttributeSet a)
                throws javax.swing.text.BadLocationException {
            replace(fb, offset, 0, s, a);
        }
    }
}
