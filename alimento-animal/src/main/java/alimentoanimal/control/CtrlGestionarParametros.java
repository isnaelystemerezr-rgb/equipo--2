package alimentoanimal.control;

import alimentoanimal.datos.ParametroDAO;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.ParametroNormativo;
import alimentoanimal.interfaz.comun.Formato;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Comparator;
import java.util.List;

/**
 * CUS-26 Gestionar parámetros normativos (caso de uso general, abstracto). Fija lo que heredan
 * CUS-27 a CUS-31: el acceso solo para el Coordinador (VR-01), la lectura de los parámetros con su
 * valor vigente y la búsqueda por clave o nombre. No existen «adicionar» ni «eliminar» parámetro:
 * las claves las usa el código y solo se modifica su valor (CUS-28).
 */
public abstract class CtrlGestionarParametros {

    public static final String GRUPO_TODOS = "Todos";

    /** Número del caso de uso concreto (27 a 31). */
    protected abstract String cus();

    protected String msg(int n) {
        return String.format("MSG-%s-%02d", cus(), n);
    }

    protected ErrorSistema error(int operacion, SQLException e) {
        return new ErrorSistema(String.format("E-%s%02d", cus(), operacion), e);
    }

    /** VR-01 (CA-01): la pantalla muestra VEN-NN-91 si no es Coordinador. */
    public static boolean tienePermiso(String opcion) {
        return Autorizacion.coordinador(opcion);
    }

    /** Todos los parámetros con su valor vigente, ordenados por grupo (orden de la lista Grupo) y clave. */
    public List<ParametroNormativo> leer() throws ErrorSistema {
        try {
            return ParametroDAO.todos().stream()
                    .sorted(Comparator.comparingInt((ParametroNormativo p) -> Listas.GRUPOS_PARAMETRO.indexOf(p.grupo()))
                            .thenComparing(ParametroNormativo::clave))
                    .toList();
        } catch (SQLException e) {
            throw error(2, e);
        }
    }

    /** VR-01 de CUS-27: el texto filtra por clave o nombre desde 3 caracteres; el grupo se combina con «Y». */
    public static List<ParametroNormativo> filtrar(List<ParametroNormativo> todos, String buscar, String grupo) {
        String b = Formato.clave(buscar);
        return todos.stream()
                .filter(p -> b.length() < 3 || Formato.clave(p.clave()).contains(b)
                        || Formato.clave(p.nombre()).contains(b))
                .filter(p -> GRUPO_TODOS.equals(grupo) || p.grupo().equals(grupo))
                .toList();
    }

    /** Valor con coma decimal y los decimales propios del parámetro (VR-04 de CUS-27). */
    public static String valor(ParametroNormativo p, BigDecimal v) {
        return Formato.decimal(v, ReglaParametro.de(p).decimales());
    }

    public static boolean esMatriz(ParametroNormativo p) {
        return Listas.MATRIZ.contains(p.clave());
    }

    /** Los cinco parámetros de la matriz, en el orden 50-30-10-7-3. */
    public static List<ParametroNormativo> matriz(List<ParametroNormativo> todos) {
        return Listas.MATRIZ.stream()
                .map(clave -> todos.stream().filter(p -> p.clave().equals(clave)).findFirst().orElseThrow())
                .toList();
    }

    /** «50,00 / 30,00 / 10,00 / 7,00 / 3,00». */
    public static String porcentajes(List<BigDecimal> valores) {
        return String.join(" / ", valores.stream().map(v -> Formato.decimal(v, 2)).toList());
    }
}
