package alimentoanimal.control;

import alimentoanimal.app.Sesion;
import alimentoanimal.datos.Conexion;
import alimentoanimal.datos.InspeccionDAO;
import alimentoanimal.datos.ObjecionDAO;
import alimentoanimal.datos.ParametroDAO;
import alimentoanimal.datos.ReservaDAO;
import alimentoanimal.entidad.Categoria;
import alimentoanimal.entidad.Concepto;
import alimentoanimal.entidad.OrdenInspeccion;
import alimentoanimal.entidad.Parcela;
import alimentoanimal.entidad.Rol;
import alimentoanimal.entidad.Superficies;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * CUS-11 Ajustar parte según acta: reemplaza las superficies declaradas por las medidas en el acta (VR-03),
 * comprueba la consistencia con CUS-12 (V-A, VR-04), deja el acta «Ajustada» y el parte «Recibido» (marcado
 * «Ajustado de oficio» si el representante se negó a firmar, VR-06). La superficie declarada original queda en
 * parte_renglon.superficie_original_ha y, para todas las categorías, en las parcelas del acta.
 * Errores: E-1101 (guardar), E-1102 (lecturas).
 */
public class CtrlAjustarParte {

    /** Estado con que se informa que otro especialista tiene el acta abierta en PNT-11-02. */
    static final String EN_TRAMITE = "Pendiente de ajuste, en trámite por otro especialista";

    private BigDecimal toleranciaMayor = BigDecimal.valueOf(20);

    /** Paso 2 (CA-10): solo el grupo Especialista. */
    public static boolean tienePermiso(String opcion) {
        return Autorizacion.tieneRol(Rol.ESPECIALISTA, opcion);
    }

    public BigDecimal toleranciaMayor() {
        return toleranciaMayor;
    }

    /** Pasos 3 a 5: actas «Pendiente de ajuste» con el parte «En inspección»; lee TOL_AJUSTE_MAYOR_PCT. */
    public List<OrdenInspeccion> pendientes() throws ErrorSistema {
        try {
            toleranciaMayor = ParametroDAO.vigentes(List.of("TOL_AJUSTE_MAYOR_PCT"))
                    .getOrDefault("TOL_AJUSTE_MAYOR_PCT", BigDecimal.valueOf(20));
            return InspeccionDAO.pendientesDeAjuste();
        } catch (SQLException e) {
            throw new ErrorSistema("E-1102", e);
        }
    }

    /** Una fila de 2.03: superficie de un cultivo antes y después del ajuste. */
    public record Fila(Concepto cultivo, BigDecimal antes, BigDecimal despues, boolean medido) {}

    /**
     * Paso 13 (VR-03): filas por cultivo y totales. {@code totalSegunParcelas} es el total anterior más la
     * diferencia de cada parcela, el «total del parte» con que V-A compara la suma de las filas.
     */
    public record Calculo(List<Parcela> parcelas, List<Fila> filas, BigDecimal totalAntes, BigDecimal totalDespues,
                          BigDecimal totalSegunParcelas, Superficies superficies) {

        /** VR-05: cambio del total en %, o null si el total anterior es 0. */
        public BigDecimal cambioPct() {
            if (totalAntes.signum() == 0) return null;
            return totalDespues.subtract(totalAntes).abs().multiply(BigDecimal.valueOf(100))
                    .divide(totalAntes, 2, RoundingMode.HALF_UP);
        }
    }

    static Calculo calcular(Categoria c, Superficies s, List<Parcela> parcelas) {
        Set<String> codigos = new LinkedHashSet<>();
        for (Concepto x : SuperficiesParte.cultivos(c)) {
            if (s.porCultivo().containsKey(x.codigo())) codigos.add(x.codigo());
        }
        for (Parcela p : parcelas) codigos.add(p.cultivo());
        List<Fila> filas = new ArrayList<>();
        BigDecimal antes = BigDecimal.ZERO, despues = BigDecimal.ZERO, diferencias = BigDecimal.ZERO;
        for (String codigo : codigos) {
            BigDecimal a = SuperficiesParte.de(s.porCultivo(), codigo);
            BigDecimal medida = null;
            for (Parcela p : parcelas) {
                if (p.cultivo().equals(codigo)) medida = (medida == null ? BigDecimal.ZERO : medida).add(p.medida());
            }
            BigDecimal d = medida == null ? a : medida;
            filas.add(new Fila(SuperficiesParte.cultivo(c, codigo), a, d, medida != null));
            antes = antes.add(a);
            despues = despues.add(d);
        }
        for (Parcela p : parcelas) diferencias = diferencias.add(p.diferencia());
        return new Calculo(parcelas, filas, antes, despues, antes.add(diferencias), s);
    }

    /** Lo que deja abrir PNT-11-02: la reserva del acta y el cálculo, o el estado que lo impide (CA-02). */
    public record Apertura(Reserva reserva, OrdenInspeccion orden, Calculo calculo, String estadoActual) {}

    /** Pasos 10 a 13. */
    public Apertura abrir(OrdenInspeccion elegida) throws ErrorSistema {
        try {
            OrdenInspeccion o = InspeccionDAO.deOrden(elegida.id());
            String estado = estadoQueImpide(o.acta() == null ? null : o.acta().estado(), o.parte().estado());
            if (estado != null) {
                return new Apertura(null, o, null, estado);
            }
            ReservaDAO.Toma t = ReservaDAO.tomar(ReservaDAO.ACTA_EN_AJUSTE, List.of(o.id()));
            if (t.conexion() == null) {
                return new Apertura(null, o, null, EN_TRAMITE);
            }
            Reserva r = new Reserva(t.conexion());
            Categoria c = o.parte().categoria();
            return new Apertura(r, o, calcular(c, InspeccionDAO.superficies(o.parte().id(), c),
                    InspeccionDAO.parcelas(o.id())), null);
        } catch (SQLException e) {
            throw new ErrorSistema("E-1102", e);
        }
    }

    /** VR-01: null si el acta sigue «Pendiente de ajuste» y el parte «En inspección»; si no, qué estado lo impide. */
    private static String estadoQueImpide(String estadoActa, String estadoParte) {
        if (!"Pendiente de ajuste".equals(estadoActa)) return estadoActa == null ? "Sin acta" : estadoActa;
        if (!"En inspeccion".equals(estadoParte)) return "parte " + estadoParte;
        return null;
    }

    /** Texto propuesto en 2.04. */
    public static String justificacionPropuesta(OrdenInspeccion o) {
        return "Ajuste según acta " + o.acta().numero();
    }

    /** VR-02 (2.04). */
    public static Errores validar(String justificacion) {
        Errores e = new Errores();
        int n = Formato.texto(justificacion).length();
        if (n < 20 || n > 300) e.agregar("2.04", Mensajes.texto("MSG-11-05"));
        return e;
    }

    /**
     * VR-04: CUS-12 (V-A) con los datos ajustados, más las restricciones del detalle que el ajuste podría romper:
     * en ganado menor, los bancos locales usados no pueden superar los bancos de proteína; en fuerza laboral,
     * debe quedar incremento de hectáreas o de instalaciones. Devuelve las discrepancias (vacía si no hay).
     */
    static List<String> discrepancias(Categoria c, Calculo k) {
        List<String> r = new ArrayList<>(CtrlValidarDatos.consistenciaAjuste(k.totalDespues(), k.totalSegunParcelas()).mensajes());
        for (Fila f : k.filas()) {
            if (c == Categoria.MENOR && f.cultivo().codigo().equals("PROTEICAS") && k.superficies().bancosLocalesUsadas() != null
                    && k.superficies().bancosLocalesUsadas().compareTo(f.despues()) > 0) {
                r.add("las hectáreas de bancos locales usadas (" + Formato.decimal(k.superficies().bancosLocalesUsadas(), 2)
                        + " ha) superarían los bancos de proteína ajustados (" + Formato.decimal(f.despues(), 2) + " ha)");
            }
            if (c == Categoria.LABORAL && f.despues().signum() == 0 && Integer.valueOf(0).equals(k.superficies().instalaciones())) {
                r.add("el parte quedaría sin incremento de hectáreas agrícolas ni de instalaciones");
            }
        }
        return r;
    }

    /** El resultado: el estado que lo impidió (CA-02), las discrepancias de CUS-12 (CA-06) o el ajuste hecho. */
    public record Ajustado(String estadoActual, List<String> discrepancias, boolean deOficio) {}

    /** Pasos 27 a 36 en una transacción, con el acta y el parte bloqueados. */
    public Ajustado aplicar(Apertura a, String justificacion) throws ErrorSistema {
        String usuario = Sesion.usuario();
        OrdenInspeccion o = a.orden();
        Categoria c = o.parte().categoria();
        String texto = Formato.texto(justificacion);
        try {
            return Conexion.transaccion(usuario, con -> {
                InspeccionDAO.Estados e = InspeccionDAO.bloquear(con, o.id());
                String estado = estadoQueImpide(e.acta(), e.parte());
                if (estado != null) {
                    return new Ajustado(estado, List.of(), false);
                }
                Calculo k = calcular(c, InspeccionDAO.superficies(con, o.parte().id(), c), InspeccionDAO.parcelas(con, o.id()));
                List<String> d = discrepancias(c, k);
                if (!d.isEmpty()) {
                    return new Ajustado(null, d, false);                       // no se escribió nada
                }
                for (Fila f : k.filas()) {
                    if (f.medido()) InspeccionDAO.ajustarSuperficie(con, o.parte().id(), c, f.cultivo().codigo(), f.despues());
                }
                InspeccionDAO.marcarAjustada(con, o.id(), texto, usuario);
                boolean deOficio = o.acta().seNego();
                if (deOficio) InspeccionDAO.marcarDeOficio(con, o.parte().id());
                Conexion.fijar(con, "app.observaciones", "Acta " + o.acta().numero() + (deOficio ? " (de oficio)" : "")
                        + ": " + texto + " · total " + Formato.decimal(k.totalAntes(), 2) + " ha → "
                        + Formato.decimal(k.totalDespues(), 2) + " ha");
                ObjecionDAO.cambiarEstado(con, o.parte().id(), "Recibido");
                return new Ajustado(null, List.of(), deOficio);
            });
        } catch (SQLException e) {
            throw new ErrorSistema("E-1101", e);
        }
    }
}
