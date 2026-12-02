package alimentoanimal.control;

import alimentoanimal.datos.Conexion;
import alimentoanimal.datos.DocumentoDAO;
import alimentoanimal.datos.InformeDAO;
import alimentoanimal.documentos.ConstanciaRemision;
import alimentoanimal.entidad.Informe;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.Remision;
import alimentoanimal.interfaz.comun.Formato;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * CUS-18 Registrar remisión del informe. Errores del sistema: E-1801 leer, E-1802 registrar.
 * Un informe oficial sigue en la lista mientras le falte algún destinatario por registrar (paso 33).
 */
public class CtrlRegistrarRemision {

    public static final String PATRON_OFICIO = "[A-Za-z0-9/-]{1,30}";

    public static boolean tienePermiso(String opcion) {
        return Autorizacion.coordinador(opcion);
    }

    /** Paso 3: informes con número IOF («Avalado» o ya «Remitido») a los que les falta algún destinatario. */
    public List<Informe> informes() throws ErrorSistema {
        try {
            List<Remision> r = InformeDAO.remisiones();
            return InformeDAO.informes().stream()
                    .filter(i -> i.numeroOficial() != null && (i.estado().equals("Avalado") || i.estado().equals("Remitido")))
                    .filter(i -> r.stream().filter(x -> x.idInforme() == i.id() && !x.organismo().equals("OTRO")).count() < 3)
                    .toList();
        } catch (SQLException e) {
            throw new ErrorSistema("E-1801", e);
        }
    }

    /** VR-04: ya existe una remisión del informe a ese destinatario (con «Otro», al mismo nombre). */
    public boolean yaRemitido(Informe i, String organismo, String nombreOtro) throws ErrorSistema {
        try {
            return InformeDAO.remisiones().stream().anyMatch(r -> r.idInforme() == i.id() && r.organismo().equals(organismo)
                    && (!organismo.equals("OTRO") || Formato.texto(nombreOtro).equalsIgnoreCase(Formato.texto(r.nombreOtro()))));
        } catch (SQLException e) {
            throw new ErrorSistema("E-1801", e);
        }
    }

    /** VR-01: dd/mm/aaaa, ≥ fecha de generación del informe oficial, ≤ hoy (MSG-18-03). */
    public static LocalDate fecha(String texto, Informe i) {
        LocalDate f = Formato.fecha(texto);
        return f == null || f.isBefore(i.fechaOficial()) || f.isAfter(LocalDate.now()) ? null : f;
    }

    public static String destinatario(String organismo, String nombreOtro) {
        return organismo.equals("OTRO") ? Formato.texto(nombreOtro) : Listas.texto(Listas.ORGANISMOS, organismo);
    }

    public record Registrada(String numero, String archivo, byte[] pdf, boolean duplicada) {}

    /** Pasos 24 a 27 en una transacción con el informe bloqueado. */
    public Registrada registrar(Informe i, String organismo, String nombreOtro, LocalDate fecha, String medio,
                                String descripcion, String oficio, String usuario) throws ErrorSistema {
        if (yaRemitido(i, organismo, nombreOtro)) return new Registrada(null, null, null, true);
        try {
            return Conexion.transaccion(usuario, con -> {
                String estado = InformeDAO.bloquear(con, i.id());
                Object[] r = InformeDAO.remitir(con, i.id(), organismo, organismo.equals("OTRO") ? Formato.texto(nombreOtro) : null,
                        fecha, medio, medio.equals("Otro") ? Formato.texto(descripcion) : null, Formato.texto(oficio), usuario);
                if ("Avalado".equals(estado)) InformeDAO.cambiarEstado(con, i.id(), "Remitido");
                String numero = (String) r[1];
                Remision rem = InformeDAO.remisiones(con).stream().filter(x -> x.id() == (int) r[0]).findFirst().orElseThrow();
                byte[] pdf = ConstanciaRemision.pdf(rem);
                String archivo = numero + ".pdf";
                DocumentoDAO.insertarDe(con, "id_remision", "DOC-18-01", numero, (int) r[0], archivo, "PDF", pdf, usuario);
                return new Registrada(numero, archivo, pdf, false);
            });
        } catch (SQLException e) {
            throw new ErrorSistema("E-1802", e);
        }
    }
}
