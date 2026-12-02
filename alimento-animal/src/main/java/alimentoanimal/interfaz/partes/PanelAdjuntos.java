package alimentoanimal.interfaz.partes;

import alimentoanimal.control.CtrlRegistrarParte;
import alimentoanimal.control.ReglasArchivo;
import alimentoanimal.entidad.Adjunto;
import alimentoanimal.entidad.Categoria;
import alimentoanimal.entidad.TipoDocumento;
import alimentoanimal.interfaz.comun.Dialogos;
import alimentoanimal.interfaz.comun.Tabla;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Archivos que se suben: «Documentos adjuntos» de los formularios del parte (CUS-01: 2.10, 3.08, 4.10,
 * 5.12, 6.09) y «Planilla rectificada» (CUS-04: 2.05). Cada archivo se revisa al agregarlo (V-07 de CUS-01,
 * VR-03 de CUS-04); si no cumple no se agrega y se muestra la ventana de archivo no válido del CUS.
 */
public class PanelAdjuntos extends JPanel {

    /** La regla del caso de uso que revisa cada archivo (formato, tamaño, cantidad). */
    public interface Revisor {
        ReglasArchivo.Revisado revisar(List<Adjunto> actuales, TipoDocumento tipo, String nombre, byte[] contenido);
    }

    private final Revisor revisor;
    private final String venArchivo;
    private final List<Adjunto> adjuntos = new ArrayList<>();
    private final Tabla tabla = new Tabla("Tipo de documento", "Archivo", "Tamaño");
    private Runnable alCambiar = () -> {};
    private final Consumer<String> alError;
    private final int maxAdjuntos;
    private final boolean bloquearAlMaximo;
    private final JButton agregar = new JButton("Agregar archivo…");

    /** CUS-01: los tipos de la categoría y VEN-01-08. */
    PanelAdjuntos(CtrlRegistrarParte ctrl, Categoria categoria) {
        this(ctrl::revisarArchivo, TipoDocumento.de(categoria), "VEN-01-08", ctrl.maxAdjuntos());
    }

    PanelAdjuntos(Revisor revisor, TipoDocumento[] tipos, String venArchivo, int maxAdjuntos) {
        this(revisor, tipos, venArchivo, null, maxAdjuntos, false,
                "PDF, JPG, PNG o XLSX; hasta 10 MB cada uno y " + maxAdjuntos + " archivos en total.");
    }

    /**
     * @param alError          dónde se informa un archivo no válido; null = en la ventana {@code venArchivo}
     * @param bloquearAlMaximo deshabilita «Agregar archivo» al llegar al máximo (el acta firmada de CUS-10 es una)
     */
    public PanelAdjuntos(Revisor revisor, TipoDocumento[] tipos, String venArchivo, Consumer<String> alError, int maxAdjuntos,
                  boolean bloquearAlMaximo, String ayuda) {
        super(new BorderLayout(0, 4));
        this.revisor = revisor;
        this.venArchivo = venArchivo;
        this.alError = alError;
        this.maxAdjuntos = maxAdjuntos;
        this.bloquearAlMaximo = bloquearAlMaximo;
        JComboBox<TipoDocumento> tipo = new JComboBox<>(tipos);
        agregar.addActionListener(e -> agregar((TipoDocumento) tipo.getSelectedItem()));
        JButton quitar = new JButton("Quitar");
        quitar.addActionListener(e -> {
            int f = tabla.getSelectedRow();
            if (f >= 0) {
                adjuntos.remove(f);
                refrescar();
            }
        });
        JPanel arriba = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        arriba.add(new JLabel("Tipo"));
        arriba.add(tipo);
        arriba.add(agregar);
        arriba.add(quitar);
        tabla.anchos(300, 220, 70);
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setPreferredSize(new Dimension(560, 24 * 5 + 26));
        add(arriba, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(new JLabel(ayuda), BorderLayout.SOUTH);
    }

    /** Pasos 42 a 44. */
    private void agregar(TipoDocumento tipo) {
        JFileChooser fc = new JFileChooser();
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        String nombre = fc.getSelectedFile().getName();
        byte[] contenido;
        try {
            contenido = Files.readAllBytes(fc.getSelectedFile().toPath());
        } catch (IOException | OutOfMemoryError e) {
            contenido = new byte[0];                       // no se pudo leer: se informa como archivo no válido
        }
        ReglasArchivo.Revisado r = revisor.revisar(adjuntos, tipo, nombre, contenido);
        if (r.error() != null) {
            if (alError != null) alError.accept(r.error());
            else Dialogos.texto(this, venArchivo, "Error", r.error(), new String[] {"Aceptar"});
            return;
        }
        adjuntos.add(r.adjunto());
        refrescar();
    }

    private void refrescar() {
        List<Object[]> filas = new ArrayList<>();
        for (Adjunto a : adjuntos) {
            filas.add(new Object[] {a.tipo().nombre, a.nombre(), Math.max(1, Math.round(a.tamano() / 1024.0)) + " KB"});
        }
        tabla.filas(filas);
        agregar.setEnabled(!bloquearAlMaximo || adjuntos.size() < maxAdjuntos);
        alCambiar.run();
    }

    /** Lo que hace la pantalla cuando se agrega o se quita un archivo (p. ej. quitar la marca de error). */
    public void alCambiar(Runnable r) {
        alCambiar = r;
    }

    public List<Adjunto> adjuntos() {
        return adjuntos;
    }
}
