package alimentoanimal.interfaz.autenticacion;

import alimentoanimal.app.Sesion;
import alimentoanimal.app.VentanaPrincipal;
import alimentoanimal.entidad.Rol;
import alimentoanimal.interfaz.comun.Estilo;
import alimentoanimal.interfaz.comun.PanelDesplazable;
import alimentoanimal.interfaz.comun.Pantalla;
import alimentoanimal.interfaz.entidades.Pnt2001EntidadesOperaciones;
import alimentoanimal.interfaz.informe.Pnt1401Informes;
import alimentoanimal.interfaz.informe.Pnt1501ConvocarCta;
import alimentoanimal.interfaz.informe.Pnt1502Convocatorias;
import alimentoanimal.interfaz.informe.Pnt1601RegistrarDictamen;
import alimentoanimal.interfaz.informe.Pnt1701InformeOficial;
import alimentoanimal.interfaz.informe.Pnt1801RegistrarRemision;
import alimentoanimal.interfaz.informe.Pnt1901RegistrarEvaluacion;
import alimentoanimal.interfaz.parametros.Pnt2601ParametrosNormativos;
import alimentoanimal.interfaz.partes.Pnt0101DatosParte;
import alimentoanimal.interfaz.partes.Pnt0201PartesPendientes;
import alimentoanimal.interfaz.partes.Pnt0401PartesObjetados;
import alimentoanimal.interfaz.partes.Pnt0501ObjecionesVencidas;
import alimentoanimal.interfaz.partes.Pnt0902InspeccionesProgramadas;
import alimentoanimal.interfaz.partes.Pnt1001InspeccionesPendientes;
import alimentoanimal.interfaz.partes.Pnt1101ActasPendientes;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * PNT-32-02 Menú principal — Especialista / PNT-33-02 Menú principal — Coordinador (paso 22).
 * Solo lista los casos de uso del rol; los demás no existen en el menú.
 * Las opciones se agrupan por tema en tarjetas: se abren con clic, con Intro o con su número (1–9),
 * y las flechas mueven el foco entre ellas.
 */
public class PntMenuPrincipal extends Pantalla {

    /** Una opción del menú: texto y caso de uso que abre. */
    private record Opcion(String texto, String cus) {
        String etiquetaCus() {
            return "CUS-" + cus.substring(0, 2);
        }

        @Override
        public String toString() {
            return texto + " (" + etiquetaCus() + ")";
        }
    }

    /** Grupo de opciones con su título. */
    private record Seccion(String titulo, List<Opcion> opciones) {}

    private static final List<Seccion> ESPECIALISTA = List.of(
            new Seccion("Partes primarios", List.of(
                    new Opcion("Registrar parte primario", "01"),
                    new Opcion("Verificar parte primario", "02"),
                    new Opcion("Solicitar rectificación de datos", "03"),
                    new Opcion("Registrar rectificación recibida", "04"),
                    new Opcion("Controlar objeciones vencidas", "05"))),
            new Seccion("Inspecciones técnicas", List.of(
                    new Opcion("Inspecciones programadas", "09"),
                    new Opcion("Registrar acta de inspección", "10"),
                    new Opcion("Ajustar parte según acta", "11"))));

    private static final List<Seccion> COORDINADOR = List.of(
            new Seccion("Informe provincial y CTA", List.of(
                    new Opcion("Elaborar informe provincial", "14"),
                    new Opcion("Registrar convocatoria del CTA", "15"),
                    new Opcion("Convocatorias registradas del CTA", "15b"),
                    new Opcion("Registrar dictamen del CTA", "16"),
                    new Opcion("Generar informe oficial", "17"))),
            new Seccion("Remisión y evaluación", List.of(
                    new Opcion("Registrar remisión del informe", "18"),
                    new Opcion("Registrar evaluación de un organismo superior", "19"))),
            new Seccion("Configuración", List.of(
                    new Opcion("Gestionar entidades productivas", "20"),
                    new Opcion("Gestionar parámetros normativos", "26"))));

    private final Rol rol;
    private final List<Tarjeta> tarjetas = new ArrayList<>();

    public PntMenuPrincipal(VentanaPrincipal ventana, Rol rol) {
        super(ventana);
        this.rol = rol;
        String p = rol == Rol.ESPECIALISTA ? "2" : "3";

        // Encabezado: logo del ministerio, usuario y rol (campo p.11) y fecha
        JPanel encabezado = new Encabezado(p + ".11", rol);

        // Opciones disponibles (campo p.12), agrupadas por sección
        JPanel lista = new JPanel();
        lista.setName(p + ".12");
        lista.setOpaque(false);
        lista.setLayout(new BoxLayout(lista, BoxLayout.Y_AXIS));
        int numero = 1;
        for (Seccion s : rol == Rol.ESPECIALISTA ? ESPECIALISTA : COORDINADOR) {
            JLabel titulo = new JLabel(s.titulo().toUpperCase(new Locale("es")));
            titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 12f));
            titulo.setForeground(Estilo.TEXTO_SUAVE);
            titulo.setBorder(BorderFactory.createEmptyBorder(14, 2, 8, 0));
            titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
            lista.add(titulo);

            JPanel rejilla = new JPanel(new GridLayout(0, 2, 12, 10));
            rejilla.setOpaque(false);
            rejilla.setAlignmentX(Component.LEFT_ALIGNMENT);
            for (Opcion o : s.opciones()) {
                Tarjeta t = new Tarjeta(o, numero++);
                tarjetas.add(t);
                rejilla.add(t);
            }
            lista.add(rejilla);
        }
        JScrollPane desplazable = new JScrollPane(new PanelDesplazable(lista));
        desplazable.setBorder(BorderFactory.createEmptyBorder());
        desplazable.setOpaque(false);
        desplazable.getViewport().setOpaque(false);
        desplazable.getVerticalScrollBar().setUnitIncrement(16);

        // Pie: ayuda de teclado y «Cerrar sesión» (p.13)
        JLabel ayuda = new JLabel("Flechas para moverse  ·  Intro para abrir  ·  1–" + tarjetas.size()
                + " para ir directo a una opción");
        ayuda.setForeground(Estilo.TEXTO_SUAVE);
        ayuda.setFont(ayuda.getFont().deriveFont(12f));
        JButton cerrar = boton(p + ".13", "Cerrar sesión", false);
        cerrar.addActionListener(e -> Sesion.solicitarCierre());
        JPanel pie = new JPanel(new BorderLayout());
        pie.add(ayuda, BorderLayout.WEST);
        pie.add(botonera(cerrar), BorderLayout.EAST);

        add(encabezado, BorderLayout.NORTH);
        add(desplazable, BorderLayout.CENTER);
        add(pie, BorderLayout.SOUTH);

        configurarTeclado();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (!tarjetas.isEmpty()) {
            SwingUtilities.invokeLater(() -> tarjetas.get(0).requestFocusInWindow());
        }
    }

    @Override
    public String cus() {
        return rol.cus;
    }

    @Override
    public String titulo() {
        return "Menú principal — " + rol.nombre;
    }

    /** Flechas entre tarjetas, Intro para abrir y los números 1–9 como acceso directo. */
    private void configurarTeclado() {
        for (Tarjeta t : tarjetas) {
            t.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "abrir");
            t.getActionMap().put("abrir", accion(e -> t.doClick()));
            int[][] flechas = {{KeyEvent.VK_LEFT, -1, 0}, {KeyEvent.VK_RIGHT, 1, 0},
                    {KeyEvent.VK_UP, 0, -1}, {KeyEvent.VK_DOWN, 0, 1}};
            for (int[] f : flechas) {
                String nombre = "mover" + f[0];
                t.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(f[0], 0), nombre);
                t.getActionMap().put(nombre, accion(e -> mover(t, f[1], f[2])));
            }
        }
        for (int i = 0; i < Math.min(9, tarjetas.size()); i++) {
            Tarjeta t = tarjetas.get(i);
            String nombre = "directo" + (i + 1);
            getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                    .put(KeyStroke.getKeyStroke(KeyEvent.VK_1 + i, 0), nombre);
            getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                    .put(KeyStroke.getKeyStroke(KeyEvent.VK_NUMPAD1 + i, 0), nombre);
            getActionMap().put(nombre, accion(e -> t.doClick()));
        }
    }

    /** Pasa el foco a la tarjeta más cercana en la dirección (dx, dy). */
    private void mover(Tarjeta desde, int dx, int dy) {
        Point a = centro(desde);
        Tarjeta mejor = null;
        long mejorDistancia = Long.MAX_VALUE;
        for (Tarjeta t : tarjetas) {
            if (t == desde) {
                continue;
            }
            Point b = centro(t);
            int ex = b.x - a.x;
            int ey = b.y - a.y;
            boolean enDireccion = dx != 0 ? Integer.signum(ex) == dx && Math.abs(ey) < desde.getHeight() / 2
                    : Integer.signum(ey) == dy;
            if (!enDireccion) {
                continue;
            }
            long distancia = dx != 0 ? Math.abs(ex) : (long) Math.abs(ey) * 4 + Math.abs(ex);
            if (distancia < mejorDistancia) {
                mejorDistancia = distancia;
                mejor = t;
            }
        }
        if (mejor == null && dx != 0) {            // al final de una fila sigue con la siguiente opción
            int i = tarjetas.indexOf(desde) + dx;
            if (i >= 0 && i < tarjetas.size()) {
                mejor = tarjetas.get(i);
            }
        }
        if (mejor != null) {
            mejor.requestFocusInWindow();
        }
    }

    private Point centro(Component c) {
        return SwingUtilities.convertPoint(c, c.getWidth() / 2, c.getHeight() / 2, this);
    }

    private static AbstractAction accion(java.util.function.Consumer<ActionEvent> hacer) {
        return new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                hacer.accept(e);
            }
        };
    }

    /** Paso 24: abre la primera pantalla del caso de uso elegido. */
    private void abrir(Opcion o) {
        if (o == null) {
            return;
        }
        switch (o.cus()) {
            case "01" -> Pnt0101DatosParte.abrir(ventana, o.texto());
            case "02" -> Pnt0201PartesPendientes.abrir(ventana, o.texto());
            case "03" -> Pnt0201PartesPendientes.abrir(ventana, o.texto(), true);   // CUS-03 extiende CUS-02: se objeta al verificar
            case "04" -> Pnt0401PartesObjetados.abrir(ventana, o.texto());
            case "05" -> Pnt0501ObjecionesVencidas.abrir(ventana, o.texto());
            case "09" -> Pnt0902InspeccionesProgramadas.abrir(ventana, o.texto());
            case "10" -> Pnt1001InspeccionesPendientes.abrir(ventana, o.texto());
            case "11" -> Pnt1101ActasPendientes.abrir(ventana, o.texto());
            case "14" -> Pnt1401Informes.abrir(ventana, o.texto());
            case "15" -> Pnt1501ConvocarCta.abrir(ventana, o.texto());
            case "15b" -> Pnt1502Convocatorias.abrir(ventana, o.texto(), 0);   // PNT-15-02 «Convocatorias» (C15.2)
            case "16" -> Pnt1601RegistrarDictamen.abrir(ventana, o.texto());
            case "17" -> Pnt1701InformeOficial.abrir(ventana, o.texto());
            case "18" -> Pnt1801RegistrarRemision.abrir(ventana, o.texto());
            case "19" -> Pnt1901RegistrarEvaluacion.abrir(ventana, o.texto());
            case "20" -> Pnt2001EntidadesOperaciones.abrir(ventana, o.texto());
            case "26" -> Pnt2601ParametrosNormativos.abrir(ventana, o.texto());
            default -> { }
        }
    }

    // --- componentes de la pantalla ---

    /** Tarjeta blanca con el logo, el usuario y su rol, y la fecha de hoy. */
    private static final class Encabezado extends JPanel {

        Encabezado(String id, Rol rol) {
            super(new BorderLayout(18, 0));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 22));

            ImageIcon logo = Estilo.logo(64);
            if (logo != null) {
                add(new JLabel(logo), BorderLayout.WEST);
            }

            JPanel textos = new JPanel();
            textos.setOpaque(false);
            textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
            JLabel saludo = new JLabel("Bienvenido(a), " + Sesion.nombre());
            saludo.setFont(saludo.getFont().deriveFont(Font.BOLD, 19f));
            saludo.setForeground(Estilo.TEXTO);
            JLabel usuarioRol = new JLabel(rol.nombre + "  ·  Delegación Provincial de la Agricultura, Pinar del Río");
            usuarioRol.setName(id);
            usuarioRol.setForeground(Estilo.TEXTO_SUAVE);
            usuarioRol.setFont(usuarioRol.getFont().deriveFont(13f));
            textos.add(Box.createVerticalGlue());
            textos.add(saludo);
            textos.add(Box.createVerticalStrut(4));
            textos.add(usuarioRol);
            textos.add(Box.createVerticalGlue());
            add(textos, BorderLayout.CENTER);

            String hoy = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy",
                    new Locale("es")));
            JLabel fecha = new JLabel(Character.toUpperCase(hoy.charAt(0)) + hoy.substring(1));
            fecha.setForeground(Estilo.TEXTO_SUAVE);
            fecha.setFont(fecha.getFont().deriveFont(12f));
            add(fecha, BorderLayout.EAST);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            g2.setColor(Estilo.BORDE);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            g2.setColor(Estilo.VERDE);
            g2.fillRoundRect(0, 0, 6, getHeight() - 1, 6, 6);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Opción del menú: número de acceso directo, nombre del caso de uso, su código y una flecha. */
    private final class Tarjeta extends JButton {

        private final Opcion opcion;
        private final int numero;
        private boolean encima;

        Tarjeta(Opcion opcion, int numero) {
            this.opcion = opcion;
            this.numero = numero;
            setName("CUS-" + opcion.cus());
            setToolTipText(opcion.toString());
            getAccessibleContext().setAccessibleName(opcion.toString());
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new java.awt.Dimension(320, 62));
            addActionListener(e -> abrir(opcion));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    encima = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    encima = false;
                    repaint();
                }
            });
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    scrollRectToVisible(new java.awt.Rectangle(0, 0, getWidth(), getHeight()));
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            boolean activa = encima || isFocusOwner();
            boolean pulsada = getModel().isPressed() && getModel().isArmed();

            // fondo y borde
            g2.setColor(pulsada ? Estilo.VERDE_CLARO.darker() : activa ? Estilo.VERDE_CLARO : Color.WHITE);
            g2.fillRoundRect(0, 0, w - 1, h - 1, 12, 12);
            g2.setColor(isFocusOwner() ? Estilo.VERDE : encima ? Estilo.VERDE_FOCO : Estilo.BORDE);
            g2.drawRoundRect(0, 0, w - 1, h - 1, 12, 12);
            if (isFocusOwner()) {
                g2.drawRoundRect(1, 1, w - 3, h - 3, 10, 10);
            }

            // número de acceso directo
            int d = 30;
            int cx = 16;
            int cy = (h - d) / 2;
            g2.setColor(activa ? Estilo.VERDE : Estilo.VERDE_CLARO);
            g2.fillOval(cx, cy, d, d);
            Font base = getFont();
            g2.setFont(base.deriveFont(Font.BOLD, 13f));
            FontMetrics fm = g2.getFontMetrics();
            String n = String.valueOf(numero);
            g2.setColor(activa ? Color.WHITE : Estilo.VERDE);
            g2.drawString(n, cx + (d - fm.stringWidth(n)) / 2, cy + (d + fm.getAscent() - fm.getDescent()) / 2);

            // código del caso de uso (a la derecha) y flecha
            g2.setFont(base.deriveFont(Font.PLAIN, 11f));
            fm = g2.getFontMetrics();
            String codigo = opcion.etiquetaCus();
            int anchoCodigo = fm.stringWidth(codigo) + 14;
            int xFlecha = w - 26;
            int xCodigo = xFlecha - 12 - anchoCodigo;
            g2.setColor(activa ? Color.WHITE : new Color(0xF1, 0xF3, 0xF2));
            g2.fillRoundRect(xCodigo, h / 2 - 10, anchoCodigo, 20, 20, 20);
            g2.setColor(Estilo.TEXTO_SUAVE);
            g2.drawString(codigo, xCodigo + 7, h / 2 + (fm.getAscent() - fm.getDescent()) / 2);

            g2.setColor(activa ? Estilo.VERDE : Estilo.TEXTO_SUAVE);
            g2.setStroke(new java.awt.BasicStroke(2f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
            int ax = xFlecha + (activa ? 4 : 0);
            g2.drawPolyline(new int[] {ax, ax + 5, ax}, new int[] {h / 2 - 6, h / 2, h / 2 + 6}, 3);

            // nombre de la opción (se recorta con «…» si no cabe)
            g2.setFont(base.deriveFont(Font.BOLD, 14f));
            fm = g2.getFontMetrics();
            int xTexto = cx + d + 14;
            int disponible = xCodigo - 10 - xTexto;
            String texto = opcion.texto();
            if (fm.stringWidth(texto) > disponible) {
                while (texto.length() > 1 && fm.stringWidth(texto + "…") > disponible) {
                    texto = texto.substring(0, texto.length() - 1);
                }
                texto = texto.trim() + "…";
            }
            g2.setColor(Estilo.TEXTO);
            g2.drawString(texto, xTexto, h / 2 + (fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }
}
