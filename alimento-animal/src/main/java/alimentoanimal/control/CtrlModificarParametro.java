package alimentoanimal.control;

import alimentoanimal.app.Sesion;
import alimentoanimal.datos.Conexion;
import alimentoanimal.datos.ParametroDAO;
import alimentoanimal.datos.ParteDAO;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.ParametroNormativo;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * CUS-28 Modificar parámetro (especialización de CUS-26). El nuevo valor se guarda como una fila nueva
 * con su «vigente desde» y su motivo: el valor anterior no se borra y los informes ya generados no
 * cambian (VR-07, VR-08). La matriz de distribución son cinco parámetros que se cambian juntos (PNT-28-03).
 */
public class CtrlModificarParametro extends CtrlGestionarParametros {

    @Override
    protected String cus() {
        return "28";
    }

    /** VR-01, VR-02, VR-03, VR-04 y VR-06 de PNT-28-02 (campos 2.03, 2.04 y 2.05). */
    public Errores validarValor(ParametroNormativo p, String nuevo, String vigencia, String motivo) {
        Errores e = new Errores();
        BigDecimal v = valorValido(e, "2.03", p, nuevo);
        if (v != null && (v.compareTo(p.valor()) == 0
                || (p.valorProgramado() != null && v.compareTo(p.valorProgramado()) == 0))) {
            e.agregar("2.03", Mensajes.texto(msg(6)));                           // CA-04
        }
        validarVigencia(e, "2.04", vigencia, List.of(p));
        validarMotivo(e, "2.05", motivo);
        return e;
    }

    /** VR-01, VR-02, VR-05, VR-04, VR-06 y VR-03 de PNT-28-03: cinco porcentajes (3.01.1-5), suma (3.02)… */
    public Errores validarMatriz(List<ParametroNormativo> matriz, List<String> nuevos, String vigencia,
                                 String motivo) {
        Errores e = new Errores();
        List<BigDecimal> valores = new ArrayList<>();
        for (int i = 0; i < matriz.size(); i++) {
            valores.add(valorValido(e, "3.01." + (i + 1), matriz.get(i), nuevos.get(i)));
        }
        BigDecimal suma = suma(nuevos);
        if (suma != null && suma.compareTo(new BigDecimal("100.00")) != 0) {
            e.agregar("3.02", Mensajes.texto(msg(9), "suma", Formato.decimal(suma, 2)));   // CA-06
        }
        validarVigencia(e, "3.03", vigencia, matriz);
        validarMotivo(e, "3.04", motivo);
        if (!e.hay()) {
            boolean alguno = false;
            for (int i = 0; i < matriz.size(); i++) {
                alguno |= valores.get(i).compareTo(matriz.get(i).valor()) != 0;
            }
            if (!alguno) {
                e.agregar("3.01.1", Mensajes.texto(msg(6)));
            }
        }
        return e;
    }

    /**
     * Paso 26: suma de los porcentajes escritos, calculada en centésimas para evitar errores de redondeo.
     * Devuelve null mientras algún valor no sea un número válido.
     */
    public static BigDecimal suma(List<String> textos) {
        long centesimas = 0;
        for (String t : textos) {
            BigDecimal v = Formato.decimal(t, 2);
            if (v == null) {
                return null;
            }
            centesimas += v.movePointRight(2).longValueExact();
        }
        return BigDecimal.valueOf(centesimas, 2);
    }

    private BigDecimal valorValido(Errores e, String campo, ParametroNormativo p, String texto) {
        if (Formato.texto(texto).isEmpty()) {
            e.agregar(campo, Mensajes.texto(msg(3)));
            return null;
        }
        ReglaParametro r = ReglaParametro.de(p);
        BigDecimal v = Formato.decimal(texto, r.decimales());
        if (v == null) {
            e.agregar(campo, Mensajes.texto(msg(4), "n", r.decimales()));
            return null;
        }
        if (v.compareTo(r.minimo()) < 0 || v.compareTo(r.maximo()) > 0) {
            e.agregar(campo, Mensajes.texto(msg(5), "mín", Formato.decimal(r.minimo(), r.decimales()),
                    "máx", Formato.decimal(r.maximo(), r.decimales()), "unidad", p.unidad()));
            return null;
        }
        return v;
    }

    /** VR-04: fecha válida, ≥ hoy, posterior al valor vigente y a cualquier cambio ya programado. */
    private void validarVigencia(Errores e, String campo, String texto, List<ParametroNormativo> params) {
        if (Formato.texto(texto).isEmpty()) {
            e.agregar(campo, Mensajes.texto(msg(3)));
            return;
        }
        LocalDate f = Formato.fecha(texto);
        if (f == null) {
            e.agregar(campo, Mensajes.texto(msg(7)));
            return;
        }
        LocalDate hoy = LocalDate.now();
        for (ParametroNormativo p : params) {
            if (f.isBefore(hoy) || !f.isAfter(p.vigenteDesde())) {
                e.agregar(campo, Mensajes.texto(msg(8)));
                return;
            }
            if (p.ultimaVigencia().isAfter(hoy) && !f.isAfter(p.ultimaVigencia())) {
                e.agregar(campo, Mensajes.texto(msg(15), "fecha", Formato.fecha(p.ultimaVigencia())));
                return;
            }
        }
    }

    private void validarMotivo(Errores e, String campo, String motivo) {
        int n = Formato.texto(motivo).length();
        if (n == 0) {
            e.agregar(campo, Mensajes.texto(msg(3)));
        } else if (n < 10 || n > 250) {
            e.agregar(campo, Mensajes.texto(msg(10)));
        }
    }

    /** Paso 33: plazos en curso que recalcularía un cambio del parámetro de plazo de entrega (CA-07). */
    public int plazosAfectados(List<ParametroNormativo> params) throws ErrorSistema {
        if (params.stream().noneMatch(p -> p.clave().equals(Listas.PLAZO_ENTREGA))) {
            return 0;
        }
        try {
            return ParteDAO.plazosAbiertos();
        } catch (SQLException e) {
            throw error(2, e);
        }
    }

    /**
     * Pasos 44 a 47 en una sola transacción: comprueba que nadie cambió los parámetros desde que se
     * abrieron (VR-09), guarda los valores nuevos con su vigencia y motivo y, si cambia el plazo de
     * entrega con vigencia hoy, recalcula los plazos de los partes en curso. Devuelve false si otro
     * usuario modificó el parámetro (CA-09).
     */
    public boolean guardar(List<ParametroNormativo> params, List<String> nuevos, String vigencia, String motivo)
            throws ErrorSistema {
        LocalDate f = Formato.fecha(vigencia);
        String m = Formato.texto(motivo);
        try {
            return Conexion.transaccion(Sesion.usuario(), con -> {
                for (ParametroNormativo p : params) {
                    if (!ParametroDAO.version(con, p.clave()).equals(p.version())) {
                        return false;
                    }
                }
                boolean recalcular = false;
                for (int i = 0; i < params.size(); i++) {
                    ParametroNormativo p = params.get(i);
                    BigDecimal v = Formato.decimal(nuevos.get(i), ReglaParametro.de(p).decimales());
                    ParametroDAO.insertar(con, p.clave(), v, f, m, Sesion.usuario());
                    recalcular |= p.clave().equals(Listas.PLAZO_ENTREGA) && f.equals(LocalDate.now());
                }
                if (recalcular) {
                    ParteDAO.recalcularPlazos(con);
                }
                return true;
            });
        } catch (SQLException e) {
            throw error(1, e);
        }
    }
}
