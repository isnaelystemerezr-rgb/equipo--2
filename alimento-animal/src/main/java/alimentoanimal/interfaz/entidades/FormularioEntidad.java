package alimentoanimal.interfaz.entidades;

import alimentoanimal.control.CtrlGestionarEntidades;
import alimentoanimal.control.Errores;
import alimentoanimal.entidad.EntidadProductiva;
import alimentoanimal.entidad.Listas;
import alimentoanimal.interfaz.comun.CampoTexto;
import alimentoanimal.interfaz.comun.Formulario;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JTextField;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Campos 2.01 a 2.07 de PNT-21-01 (Adicionar entidad) y PNT-23-02 (Modificar entidad): código y estado
 * de solo lectura; nombre, tipo, municipio, teléfono y correo editables. Valida cada campo al salir
 * de él (CUS-21 paso 7, CUS-23 paso 14) mostrando solo los errores de los campos ya visitados.
 */
public class FormularioEntidad extends Formulario {

    private final JTextField codigo = new JTextField();
    private final CampoTexto nombre = new CampoTexto(null, 100);
    private final JComboBox<String> tipo = new JComboBox<>(Listas.TIPOS_ENTIDAD.toArray(new String[0]));
    private final JComboBox<String> municipio = new JComboBox<>(Listas.MUNICIPIOS.toArray(new String[0]));
    private final CampoTexto telefono = new CampoTexto(null, 16);
    private final CampoTexto correo = new CampoTexto(null, 80);
    private final JTextField estado = new JTextField();
    private final Set<String> visitados = new HashSet<>();
    private EntidadProductiva base;

    public FormularioEntidad() {
        codigo.setEditable(false);
        estado.setEditable(false);
        tipo.setSelectedIndex(-1);
        municipio.setSelectedIndex(-1);
        agregar("2.01", "Código", codigo);
        agregar("2.02", "Nombre", nombre);
        agregar("2.03", "Tipo", tipo);
        agregar("2.04", "Municipio", municipio);
        agregar("2.05", "Teléfono", telefono);
        agregar("2.06", "Correo", correo);
        agregar("2.07", "Estado", estado);
    }

    /** Validación en línea: {@code validador} devuelve los errores de todos los campos. */
    public void validarAlSalir(Supplier<Errores> validador) {
        JComponent[] campos = {nombre, tipo, municipio, telefono, correo};
        for (JComponent c : campos) {
            c.addFocusListener(new FocusAdapter() {
                @Override
                public void focusLost(FocusEvent e) {
                    if (e.isTemporary()) {
                        return;
                    }
                    visitados.add(c.getName());
                    Errores todos = validador.get();
                    for (JComponent campo : campos) {
                        String id = campo.getName();
                        if (visitados.contains(id) && todos.tiene(id)) {
                            marcar(id, todos.todos().get(id));
                        } else {
                            limpiar(id);
                        }
                    }
                }
            });
        }
    }

    /** Formulario vacío de una entidad nueva (CUS-21, paso 5). */
    public void nueva(String codigoSiguiente) {
        base = null;
        codigo.setText(codigoSiguiente);
        estado.setText("Activa");
    }

    /** Formulario con los datos de la entidad (CUS-23, paso 11). */
    public void cargar(EntidadProductiva e) {
        base = e;
        codigo.setText(e.codigo());
        nombre.setText(e.nombre());
        tipo.setSelectedItem(e.tipo());
        municipio.setSelectedItem(e.municipio());
        telefono.setText(e.telefono() == null ? "" : e.telefono());
        correo.setText(e.correo() == null ? "" : e.correo());
        estado.setText(e.estado());
    }

    /** Lo escrito, recortado (sección 2.1). */
    public EntidadProductiva datos() {
        return CtrlGestionarEntidades.datos(base, nombre.getText(), (String) tipo.getSelectedItem(),
                (String) municipio.getSelectedItem(), telefono.getText(), correo.getText());
    }

    /** ¿Se escribió o eligió algo? (CUS-21, paso 29). */
    public boolean hayDatos() {
        return !nombre.getText().isBlank() || tipo.getSelectedIndex() >= 0 || municipio.getSelectedIndex() >= 0
                || !telefono.getText().isBlank() || !correo.getText().isBlank();
    }

    /** Código mostrado en 2.01. */
    public String codigo() {
        return codigo.getText();
    }

    public void enfocar() {
        nombre.requestFocusInWindow();
    }
}
