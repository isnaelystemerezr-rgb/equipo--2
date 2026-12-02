package alimentoanimal.control;

import alimentoanimal.app.Sesion;
import alimentoanimal.datos.Conexion;
import alimentoanimal.datos.ObjecionDAO;
import alimentoanimal.datos.ParametroDAO;
import alimentoanimal.entidad.ParteObjetado;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * CUS-08 Conceder prórroga (especialización de CUS-05): una sola prórroga de 1 a PRORROGA_MAX_H horas. La
 * nueva fecha límite pasa a ser la vigente de la objeción; el parte sigue «Objetado». No genera documento.
 * Errores: E-0801/0802.
 */
public class CtrlConcederProrroga extends CtrlControlarObjeciones {

    public static final int HORAS_INICIALES = 12;

    private int maxHoras = 24;

    @Override
    protected String cus() {
        return "08";
    }

    /** Pasos 2 a 5: VR-04 (sin prórroga previa), VR-05 (sigue «Objetado») y reserva. */
    public Apertura abrir(ParteObjetado elegido) throws ErrorSistema {
        try {
            maxHoras = ParametroDAO.vigentes(List.of("PRORROGA_MAX_H")).getOrDefault("PRORROGA_MAX_H",
                    BigDecimal.valueOf(24)).intValue();
            ParteObjetado actual = ObjecionDAO.deObjecion(elegido.objecion().id());
            if (actual.objecion().prorroga()) {
                return new Apertura(null, List.of(actual), new Cambio(actual, PRORROGA_PREVIA));
            }
        } catch (SQLException e) {
            throw error(2, e);
        }
        return abrirReservando(List.of(elegido));
    }

    /** Estado con que se informa que el parte ya tiene prórroga (VEN-08-03 en lugar de VEN-08-04). */
    public static final String PRORROGA_PREVIA = "con prórroga";

    /** PRORROGA_MAX_H leído al abrir (24 si no se ha leído). */
    public int maxHoras() {
        return maxHoras;
    }

    /** VR-01: entero de 1 a PRORROGA_MAX_H escrito solo con dígitos; null si no cumple. */
    public Integer horas(String texto) {
        String t = Formato.texto(texto);
        if (!t.matches("\\d{1,2}")) return null;
        int h = Integer.parseInt(t);
        return h >= 1 && h <= maxHoras ? h : null;
    }

    /** Pasos 12-14: VR-01 (1.02) y VR-03 (1.04). */
    public Errores validar(String horas, String observacion) {
        Errores e = new Errores();
        if (horas(horas) == null) e.agregar("1.02", Mensajes.texto("MSG-08-02"));
        if (!observacionValida(observacion)) e.agregar("1.04", Mensajes.texto("MSG-08-01"));
        return e;
    }

    /** VR-02: fecha-hora actual más las horas (1.03). */
    public static LocalDateTime nuevaFechaLimite(LocalDateTime ahora, int horas) {
        return ahora.plusHours(horas);
    }

    /** La nueva fecha límite guardada, o lo que lo impidió (prórroga previa o cambio de estado). */
    public record Otorgada(LocalDateTime fechaLimite, Cambio cambio) {}

    /** Pasos 19 a 22: revalida VR-04 y VR-05 con la objeción bloqueada y guarda la prórroga. */
    public Otorgada otorgar(ParteObjetado p, int horas, String observacion) throws ErrorSistema {
        String usuario = Sesion.usuario();
        try {
            return Conexion.transaccion(usuario, con -> {
                ObjecionDAO.Estados e = ObjecionDAO.bloquear(con, p.objecion().id());
                if (e.prorroga() || !"Objetado".equals(e.parte()) || !"Abierta".equals(e.objecion())) {
                    ParteObjetado actual = ObjecionDAO.deObjecion(con, p.objecion().id());
                    return new Otorgada(null, new Cambio(actual, e.prorroga() ? PRORROGA_PREVIA : actual.parte().estadoTexto()));
                }
                return new Otorgada(ObjecionDAO.prorrogar(con, p.objecion().id(), horas, Formato.texto(observacion), usuario), null);
            });
        } catch (SQLException e) {
            throw error(1, e);
        }
    }
}
