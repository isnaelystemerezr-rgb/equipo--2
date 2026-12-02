package alimentoanimal.control;

import alimentoanimal.datos.AdjuntoDAO;
import alimentoanimal.datos.Conexion;
import alimentoanimal.datos.DocumentoDAO;
import alimentoanimal.datos.InformeDAO;
import alimentoanimal.documentos.ConstanciaEvaluacion;
import alimentoanimal.entidad.Adjunto;
import alimentoanimal.entidad.Informe;
import alimentoanimal.entidad.Remision;
import alimentoanimal.entidad.TipoDocumento;
import alimentoanimal.interfaz.comun.Formato;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * CUS-19 Registrar evaluación de un organismo superior. La evaluación se guarda en la remisión al organismo
 * (informe_remision): los organismos que se ofrecen son los destinatarios del informe que aún no lo evaluaron.
 * VR-06: todas evaluadas y «Aprobado» → informe «Aprobado»; alguna con otro resultado → «En ajuste»; si no, sigue
 * «Remitido». Errores del sistema: E-1901 leer, E-1902 registrar.
 */
public class CtrlRegistrarEvaluacion {

    public static final int[] OBSERVACIONES = {20, 800};

    public static boolean tienePermiso(String opcion) {
        return Autorizacion.coordinador(opcion);
    }

    /** Paso 3: informes «Remitido» con alguna remisión sin evaluar. */
    public List<Informe> informes() throws ErrorSistema {
        try {
            List<Remision> r = InformeDAO.remisiones();
            return InformeDAO.informes().stream().filter(i -> i.estado().equals("Remitido"))
                    .filter(i -> r.stream().anyMatch(x -> x.idInforme() == i.id() && x.numeroEvaluacion() == null)).toList();
        } catch (SQLException e) {
            throw new ErrorSistema("E-1901", e);
        }
    }

    /** 19.02: remisiones del informe pendientes de evaluación. */
    public List<Remision> pendientes(Informe i) throws ErrorSistema {
        try {
            return InformeDAO.remisiones().stream().filter(x -> x.idInforme() == i.id() && x.numeroEvaluacion() == null).toList();
        } catch (SQLException e) {
            throw new ErrorSistema("E-1901", e);
        }
    }

    /** VR-01: dd/mm/aaaa, ≥ fecha de remisión, ≤ hoy (MSG-19-03). */
    public static LocalDate fecha(String texto, Remision r) {
        LocalDate f = Formato.fecha(texto);
        return f == null || f.isBefore(r.fecha()) || f.isAfter(LocalDate.now()) ? null : f;
    }

    public ReglasArchivo.Revisado revisarArchivo(List<Adjunto> actuales, TipoDocumento tipo, String nombre, byte[] contenido) {
        return ReglasArchivo.revisar(actuales, tipo, nombre, contenido, 5, 10, "MSG-19-08", "MSG-19-08", Set.of("PDF", "JPG", "PNG"));
    }

    /** Número EVA, nuevo estado del informe (o null si no cambia), constancia; o ya evaluada (VR-05). */
    public record Registrada(String numero, String estadoInforme, String archivo, byte[] pdf, boolean yaEvaluada) {}

    /** Pasos 24 a 27 en una transacción con el informe bloqueado. */
    public Registrada registrar(Remision r, LocalDate fecha, String documento, String resultado, String observaciones,
                                List<Adjunto> archivos, String usuario) throws ErrorSistema {
        try {
            return Conexion.transaccion(usuario, con -> {
                InformeDAO.bloquear(con, r.idInforme());
                for (Adjunto a : archivos) AdjuntoDAO.insertarDe(con, "id_remision", r.id(), a, usuario);
                String numero = InformeDAO.evaluar(con, r.id(), fecha, Formato.texto(documento).isEmpty() ? null : Formato.texto(documento),
                        resultado, Formato.texto(observaciones).isEmpty() ? null : Formato.texto(observaciones), usuario);
                if (numero == null) throw new YaEvaluada();
                List<String> resultados = InformeDAO.resultados(con, r.idInforme());
                String nuevo = null;
                if (resultados.stream().anyMatch(x -> x != null && !x.equals("Aprobado"))) nuevo = "En ajuste";
                else if (resultados.stream().allMatch("Aprobado"::equals)) nuevo = "Aprobado";
                if (nuevo != null) InformeDAO.cambiarEstado(con, r.idInforme(), nuevo);
                Remision evaluada = InformeDAO.remisiones(con).stream().filter(x -> x.id() == r.id()).findFirst().orElseThrow();
                byte[] pdf = ConstanciaEvaluacion.pdf(evaluada, archivos);
                String archivo = numero + ".pdf";
                DocumentoDAO.insertarDe(con, "id_remision", "DOC-19-01", numero, r.id(), archivo, "PDF", pdf, usuario);
                return new Registrada(numero, nuevo, archivo, pdf, false);
            });
        } catch (YaEvaluada e) {
            return new Registrada(null, null, null, null, true);
        } catch (SQLException e) {
            throw new ErrorSistema("E-1902", e);
        }
    }

    /** Otra sesión registró antes la evaluación de esa remisión: se deshace la transacción. */
    static final class YaEvaluada extends SQLException {}
}
