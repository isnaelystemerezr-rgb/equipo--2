package alimentoanimal.control;

import alimentoanimal.app.Sesion;
import alimentoanimal.datos.AdjuntoDAO;
import alimentoanimal.datos.Conexion;
import alimentoanimal.datos.DocumentoDAO;
import alimentoanimal.datos.InspeccionDAO;
import alimentoanimal.datos.ParametroDAO;
import alimentoanimal.documentos.ActaDeInspeccion;
import alimentoanimal.documentos.ConstanciaNegativaFirma;
import alimentoanimal.entidad.Adjunto;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.OrdenInspeccion;
import alimentoanimal.entidad.Parcela;
import alimentoanimal.entidad.Rol;
import alimentoanimal.entidad.TipoDocumento;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * CUS-10 Registrar acta de inspección: valida la medición de cada parcela, el resultado, las firmas y el acta
 * firmada o la constancia de oficio (VR-01 a VR-09) y, en una transacción, cierra el acta (número AIC), deja la
 * orden «Realizada» y el acta «Pendiente de ajuste», guarda el acta firmada y genera DOC-10-01 (y DOC-10-02 con
 * el número CNF si el representante se negó a firmar). El parte sigue «En inspección» hasta CUS-11.
 * Errores: E-1001 (guardar), E-1002 (lecturas).
 */
public class CtrlRegistrarActa {

    private static final BigDecimal MAX_HA = new BigDecimal("99999.99");
    private static final String PATRON_NOMBRE = "[A-Za-zÁÉÍÓÚáéíóúÑñ ]{3,80}";

    private BigDecimal tolerancia = BigDecimal.TEN;
    private BigDecimal toleranciaMayor = BigDecimal.valueOf(20);
    private int maxMb = 10;

    /** Paso 2 (CA-14): solo el grupo Especialista. */
    public static boolean tienePermiso(String opcion) {
        return Autorizacion.tieneRol(Rol.ESPECIALISTA, opcion);
    }

    /** TOL_AJUSTE_PCT [C12]: por encima, aviso VEN-10-04. */
    public BigDecimal tolerancia() {
        return tolerancia;
    }

    /** TOL_AJUSTE_MAYOR_PCT: por encima, aviso MSG-10-26 en el encabezado. */
    public BigDecimal toleranciaMayor() {
        return toleranciaMayor;
    }

    /** Pasos 3 a 5: órdenes «Programada» con el parte «En inspección»; lee también los parámetros. */
    public List<OrdenInspeccion> pendientes() throws ErrorSistema {
        try {
            Map<String, BigDecimal> p = ParametroDAO.vigentes(List.of("TOL_AJUSTE_PCT", "TOL_AJUSTE_MAYOR_PCT", "MAX_MB_ADJUNTO"));
            tolerancia = p.getOrDefault("TOL_AJUSTE_PCT", BigDecimal.TEN);
            toleranciaMayor = p.getOrDefault("TOL_AJUSTE_MAYOR_PCT", BigDecimal.valueOf(20));
            maxMb = p.getOrDefault("MAX_MB_ADJUNTO", BigDecimal.TEN).intValue();
            return InspeccionDAO.pendientesDeActa();
        } catch (SQLException e) {
            throw new ErrorSistema("E-1002", e);
        }
    }

    /** La orden releída con sus parcelas, o su estado si ya no está «Programada» (VR-09, CA-10). */
    public record Apertura(OrdenInspeccion orden, List<Parcela> parcelas, String estadoActual) {}

    /** Pasos 10 a 12. */
    public Apertura abrir(OrdenInspeccion o) throws ErrorSistema {
        try {
            OrdenInspeccion actual = InspeccionDAO.deOrden(o.id());
            if (!"Programada".equals(actual.estado())) {
                return new Apertura(actual, List.of(), actual.estadoTexto());
            }
            return new Apertura(actual, InspeccionDAO.parcelas(o.id()), null);
        } catch (SQLException e) {
            throw new ErrorSistema("E-1002", e);
        }
    }

    /** VR-01 (2.02): el mensaje (MSG-10-04 formato, MSG-10-03 rango) o null. */
    public static String errorFecha(String texto, LocalDate fechaOrden, LocalDate hoy) {
        LocalDate f = Formato.fecha(texto);
        if (f == null) return Mensajes.texto("MSG-10-04");
        if (f.isBefore(fechaOrden) || f.isAfter(hoy)) {
            return Mensajes.texto("MSG-10-03", "fecha orden", Formato.fecha(fechaOrden));
        }
        return null;
    }

    /** VR-02: medida con coma, hasta 2 decimales, de 0,00 a 99 999,99; null si no cumple. */
    public static BigDecimal medida(String texto) {
        BigDecimal m = Formato.decimal(texto, 2);
        return m == null || m.compareTo(MAX_HA) > 0 ? null : m.setScale(2, RoundingMode.HALF_UP);
    }

    /** VR-05: Dif. % = (medida − declarada) ÷ declarada × 100; null si la declarada es 0 («n/a»). */
    public static BigDecimal difPct(BigDecimal declarada, BigDecimal medida) {
        if (declarada.signum() == 0) return null;
        return medida.subtract(declarada).multiply(BigDecimal.valueOf(100)).divide(declarada, 2, RoundingMode.HALF_UP);
    }

    /** Una fila de 2.03 tal como está escrita. {@code metodo} es el valor de la base o null. */
    public record Medicion(Parcela parcela, String medida, String metodo, String observacion) {

        /** VR-04: la observación es obligatoria si la medida es válida y distinta de la declarada. */
        public boolean observacionObligatoria() {
            BigDecimal m = CtrlRegistrarActa.medida(medida);
            return m != null && m.compareTo(parcela.declarada()) != 0;
        }
    }

    /**
     * VR-06 (paso 22): «Conforme» si todas las parcelas están medidas sin diferencia; «Con ajuste» si alguna
     * medida difiere; null mientras no se pueda proponer.
     */
    public static String resultadoPropuesto(List<Medicion> filas) {
        boolean todas = true;
        for (Medicion f : filas) {
            BigDecimal m = medida(f.medida());
            if (m == null) todas = false;
            else if (m.compareTo(f.parcela().declarada()) != 0) return Listas.CON_AJUSTE;
        }
        return todas ? Listas.CONFORME : null;
    }

    /** Celdas de 2.03 con error: [fila][0] medida, [fila][1] método, [fila][2] observación. */
    public static boolean[][] celdasConError(List<Medicion> filas) {
        boolean[][] r = new boolean[filas.size()][3];
        for (int i = 0; i < filas.size(); i++) {
            Medicion f = filas.get(i);
            r[i][0] = medida(f.medida()) == null;
            r[i][1] = f.metodo() == null;
            int n = Formato.texto(f.observacion()).length();
            r[i][2] = f.observacionObligatoria() && (n < 20 || n > 300) || n > 300;
        }
        return r;
    }

    /** Pasos 38-39: todas las reglas en una pasada. {@code firma} es el valor de la base o null. */
    public static Errores validar(String fecha, LocalDate fechaOrden, LocalDate hoy, List<Medicion> filas,
                                  String resultado, boolean declaracion, String nombre, String cargo, String firma,
                                  List<Adjunto> archivos, String constancia) {
        Errores e = new Errores();
        String f = errorFecha(fecha, fechaOrden, hoy);
        if (f != null) e.agregar("2.02", f);
        List<String> tabla = new ArrayList<>();
        int sinMedir = 0;
        boolean formato = false, metodo = false, observacion = false;
        boolean[][] celdas = celdasConError(filas);
        for (int i = 0; i < filas.size(); i++) {
            if (Formato.texto(filas.get(i).medida()).isEmpty()) sinMedir++;
            else formato |= celdas[i][0];
            metodo |= celdas[i][1];
            observacion |= celdas[i][2];
        }
        if (formato) tabla.add(Mensajes.texto("MSG-10-05"));
        if (sinMedir > 0) tabla.add(Mensajes.texto("MSG-10-15", "n", sinMedir));
        if (metodo) tabla.add(Mensajes.texto("MSG-10-06"));
        if (observacion) tabla.add(Mensajes.texto("MSG-10-07"));
        if (!tabla.isEmpty()) e.agregar("2.03", String.join("\n", tabla));
        if (resultado == null) {
            e.agregar("2.04", Mensajes.texto("MSG-10-16"));
        } else if (Listas.CONFORME.equals(resultado) && Listas.CON_AJUSTE.equals(resultadoPropuesto(filas))) {
            e.agregar("2.04", Mensajes.texto("MSG-10-17"));
        }
        if (!declaracion) e.agregar("2.05", Mensajes.texto("MSG-10-13"));
        int c = Formato.texto(cargo).length();
        if (!Formato.texto(nombre).matches(PATRON_NOMBRE) || c < 3 || c > 80) e.agregar("2.06", Mensajes.texto("MSG-10-09"));
        if (firma == null) {
            e.agregar("2.07", Mensajes.texto("MSG-10-10"));
        } else if ("Firmo".equals(firma)) {
            if (archivos.isEmpty()) e.agregar("2.08", Mensajes.texto("MSG-10-11"));
        } else {
            int n = Formato.texto(constancia).length();
            if (n < 50 || n > 500) e.agregar("2.09", Mensajes.texto("MSG-10-14"));
        }
        return e;
    }

    /** VR-08 al salir de 2.06 (paso 28): el mensaje o null; solo se revisa lo que ya se escribió. */
    public static String errorRepresentante(String nombre, String cargo) {
        String n = Formato.texto(nombre), c = Formato.texto(cargo);
        boolean malNombre = !n.isEmpty() && !n.matches(PATRON_NOMBRE);
        boolean malCargo = !c.isEmpty() && (c.length() < 3 || c.length() > 80);
        return malNombre || malCargo ? Mensajes.texto("MSG-10-09") : null;
    }

    /** Pasos 32 a 34: un solo archivo PDF, JPG o PNG hasta MAX_MB_ADJUNTO (MSG-10-12). */
    public ReglasArchivo.Revisado revisarArchivo(List<Adjunto> actuales, TipoDocumento tipo, String nombre, byte[] contenido) {
        return ReglasArchivo.revisar(actuales, tipo, nombre, contenido, 1, maxMb, "MSG-10-12", "MSG-10-12",
                Set.of("PDF", "JPG", "PNG"));
    }

    public int maxMb() {
        return maxMb;
    }

    /** El acta cerrada y sus documentos, o el estado de la orden si ya no estaba «Programada» (CA-10). */
    public record Cerrada(String acta, String constancia, byte[] pdfActa, String archivoActa, byte[] pdfConstancia,
                          String archivoConstancia, String estadoActual) {}

    /** Pasos 45 a 53 en una transacción, con la orden bloqueada (VR-09). */
    public Cerrada cerrar(Apertura a, LocalDate fecha, List<Medicion> filas, String resultado, String nombre,
                          String cargo, String firma, Adjunto archivo, String constancia) throws ErrorSistema {
        String usuario = Sesion.usuario();
        String especialista = Sesion.nombre() + " (" + usuario + ")";
        int idOrden = a.orden().id();
        try {
            return Conexion.transaccion(usuario, con -> {
                InspeccionDAO.Estados e = InspeccionDAO.bloquear(con, idOrden);
                if (!"Programada".equals(e.orden())) {
                    return new Cerrada(null, null, null, null, null, null,
                            InspeccionDAO.deOrden(con, idOrden).estadoTexto());
                }
                for (Medicion f : filas) {
                    String obs = Formato.texto(f.observacion());
                    Parcela p = f.parcela();
                    InspeccionDAO.medir(con, idOrden, new Parcela(p.id(), p.nombre(), p.cultivo(), p.declarada(),
                            medida(f.medida()), f.metodo(), obs.isEmpty() ? null : obs));
                }
                boolean seNego = "Se nego".equals(firma);
                InspeccionDAO.cerrarActa(con, idOrden, fecha, resultado, Formato.texto(nombre), Formato.texto(cargo),
                        firma, seNego ? Formato.texto(constancia) : null, usuario);
                Adjunto guardado = seNego ? null : AdjuntoDAO.insertarDeOrden(con, idOrden, archivo, usuario);
                OrdenInspeccion o = InspeccionDAO.deOrden(con, idOrden);
                List<Parcela> parcelas = InspeccionDAO.parcelas(con, idOrden);
                byte[] pdf = ActaDeInspeccion.generar(o, parcelas, especialista, guardado);
                String archivoActa = ActaDeInspeccion.nombreArchivo(o.acta().numero());
                DocumentoDAO.insertarDeOrden(con, "DOC-10-01", o.acta().numero(), idOrden, archivoActa, "PDF", pdf, usuario);
                byte[] pdfC = null;
                String archivoC = null;
                if (seNego) {
                    pdfC = ConstanciaNegativaFirma.generar(o, especialista);
                    archivoC = ConstanciaNegativaFirma.nombreArchivo(o.acta().numeroConstancia());
                    DocumentoDAO.insertarDeOrden(con, "DOC-10-02", o.acta().numeroConstancia(), idOrden, archivoC, "PDF",
                            pdfC, usuario);
                }
                return new Cerrada(o.acta().numero(), o.acta().numeroConstancia(), pdf, archivoActa, pdfC, archivoC, null);
            });
        } catch (SQLException e) {
            throw new ErrorSistema("E-1001", e);
        }
    }
}
