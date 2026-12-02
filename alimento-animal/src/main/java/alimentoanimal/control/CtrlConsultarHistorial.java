package alimentoanimal.control;

import alimentoanimal.datos.ParametroDAO;
import alimentoanimal.entidad.CambioHistorial;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.ParametroNormativo;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * CUS-29 Consultar historial de cambios (especialización de CUS-26). Solo lectura (VR-04).
 * Los cambios de la matriz se muestran con los cinco porcentajes en una sola fila; con «Todos los
 * parámetros» se incluyen las altas y bajas de días no hábiles (paso 17).
 */
public class CtrlConsultarHistorial extends CtrlGestionarParametros {

    /** Una opción de la lista «Parámetro» (1.01). */
    public record Opcion(String etiqueta, String clave) {
        @Override
        public String toString() {
            return etiqueta;
        }
    }

    public static final String TODOS = "*";
    public static final String MATRIZ = "MATRIZ";

    /** Período ya validado. */
    public record Periodo(LocalDate desde, LocalDate hasta) {}

    private Map<String, ParametroNormativo> porClave = Map.of();

    @Override
    protected String cus() {
        return "29";
    }

    /** Paso 4: «Todos los parámetros», cada clave y la matriz de distribución como una sola opción. */
    public List<Opcion> opciones() throws ErrorSistema {
        List<ParametroNormativo> todos = leer();
        porClave = new LinkedHashMap<>();
        todos.forEach(p -> porClave.put(p.clave(), p));
        List<Opcion> lista = new ArrayList<>();
        lista.add(new Opcion("Todos los parámetros", TODOS));
        boolean matrizAgregada = false;
        for (ParametroNormativo p : todos) {
            if (esMatriz(p)) {
                if (!matrizAgregada) {
                    lista.add(new Opcion("Matriz de distribución (" + String.join(", ", Listas.MATRIZ) + ")", MATRIZ));
                    matrizAgregada = true;
                }
            } else {
                lista.add(new Opcion(p.clave(), p.clave()));
            }
        }
        return lista;
    }

    /** VR-01 y VR-02 (campos 1.01, 1.02, 1.03). Las fechas vacías toman el valor por defecto. */
    public Errores validar(Opcion opcion, String desde, String hasta) {
        Errores e = new Errores();
        if (opcion == null) {
            e.agregar("1.01", Mensajes.texto(msg(2)));
        }
        LocalDate d = fechaO(desde, LocalDate.of(LocalDate.now().getYear(), 1, 1));
        LocalDate h = fechaO(hasta, LocalDate.now());
        if (d == null) {
            e.agregar("1.02", Mensajes.texto(msg(3)));
        }
        if (h == null) {
            e.agregar("1.03", Mensajes.texto(msg(3)));
        } else if (h.isAfter(LocalDate.now())) {
            e.agregar("1.03", Mensajes.texto(msg(5)));
        }
        if (d != null && h != null && d.isAfter(h)) {
            e.agregar("1.02", Mensajes.texto(msg(4)));
        }
        return e;
    }

    public Periodo periodo(String desde, String hasta) {
        return new Periodo(fechaO(desde, LocalDate.of(LocalDate.now().getYear(), 1, 1)), fechaO(hasta, LocalDate.now()));
    }

    private static LocalDate fechaO(String texto, LocalDate porDefecto) {
        return Formato.texto(texto).isEmpty() ? porDefecto : Formato.fecha(texto);
    }

    /** Pasos 14 a 18: cambios del período, el más reciente primero. */
    public List<CambioHistorial> consultar(Opcion opcion, Periodo p) throws ErrorSistema {
        try {
            String clave = MATRIZ.equals(opcion.clave()) ? TODOS : opcion.clave();
            List<ParametroDAO.Cambio> cambios = ParametroDAO.historial(clave, p.desde(), p.hasta());
            List<CambioHistorial> filas = new ArrayList<>();
            Map<LocalDateTime, List<ParametroDAO.Cambio>> matrices = new LinkedHashMap<>();
            for (ParametroDAO.Cambio c : cambios) {
                if (Listas.MATRIZ.contains(c.clave())) {
                    matrices.computeIfAbsent(c.fechaHora(), k -> new ArrayList<>()).add(c);
                } else if (!MATRIZ.equals(opcion.clave())) {
                    ParametroNormativo par = porClave.get(c.clave());
                    filas.add(new CambioHistorial(c.fechaHora(), c.clave(),
                            c.anterior() == null ? "—" : texto(par, c.anterior()), texto(par, c.nuevo()),
                            c.vigenteDesde(), c.usuario(), c.motivo()));
                }
            }
            if (TODOS.equals(opcion.clave()) || MATRIZ.equals(opcion.clave())) {
                matrices.values().forEach(grupo -> filas.add(filaMatriz(grupo)));
            }
            if (TODOS.equals(opcion.clave())) {
                for (ParametroDAO.CambioDia d : ParametroDAO.historialDias(p.desde(), p.hasta())) {
                    String detalle = d.accion() + " " + Formato.fecha(d.fecha()) + " – «" + d.descripcion() + "»";
                    filas.add(new CambioHistorial(d.fechaHora(), "Día no hábil",
                            "Eliminar".equals(d.accion()) ? detalle : "—",
                            "Adicionar".equals(d.accion()) ? detalle : "—",
                            d.fecha(), d.usuario(), d.motivo() == null ? "—" : d.motivo()));
                }
            }
            filas.sort(Comparator.comparing(CambioHistorial::fechaHora).reversed());
            return filas;
        } catch (SQLException e) {
            throw error(1, e);
        }
    }

    /** Un cambio de la matriz: los cinco porcentajes registrados en la misma operación, en una fila. */
    private static CambioHistorial filaMatriz(List<ParametroDAO.Cambio> grupo) {
        List<String> antes = new ArrayList<>();
        List<String> despues = new ArrayList<>();
        for (String clave : Listas.MATRIZ) {
            ParametroDAO.Cambio c = grupo.stream().filter(x -> x.clave().equals(clave)).findFirst().orElse(null);
            antes.add(c == null || c.anterior() == null ? "—" : Formato.decimal(c.anterior(), 2));
            despues.add(c == null ? "—" : Formato.decimal(c.nuevo(), 2));
        }
        ParametroDAO.Cambio primero = grupo.get(0);
        return new CambioHistorial(primero.fechaHora(), "Matriz de distribución", String.join(" / ", antes),
                String.join(" / ", despues), primero.vigenteDesde(), primero.usuario(), primero.motivo());
    }

    private static String texto(ParametroNormativo p, BigDecimal v) {
        return p == null ? v.stripTrailingZeros().toPlainString().replace('.', ',') : CtrlGestionarParametros.valor(p, v);
    }
}
