package alimentoanimal.control;

import alimentoanimal.datos.Conexion;
import alimentoanimal.datos.DocumentoDAO;
import alimentoanimal.datos.InformeDAO;
import alimentoanimal.datos.ParteDAO;
import alimentoanimal.documentos.InformeOficial;
import alimentoanimal.entidad.Balance;
import alimentoanimal.entidad.Convocatoria;
import alimentoanimal.entidad.Informe;
import alimentoanimal.entidad.Parte;
import alimentoanimal.entidad.Renglon;
import alimentoanimal.interfaz.comun.Mensajes;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * CUS-17 Generar informe oficial. «Regenerar» (VR-03) conserva el número IOF y guarda el documento nuevo como
 * versión siguiente de DOC-17-01 [C14]; la anterior se conserva y se descarga la última. Errores del sistema:
 * E-1701 leer, E-1702 generar.
 */
public class CtrlInformeOficial {

    public static boolean tienePermiso(String opcion) {
        return Autorizacion.coordinador(opcion);
    }

    /** Paso 3: informes «Avalado». */
    public List<Informe> avalados() throws ErrorSistema {
        try {
            return InformeDAO.informes().stream().filter(i -> i.estado().equals("Avalado")).toList();
        } catch (SQLException e) {
            throw new ErrorSistema("E-1701", e);
        }
    }

    /** El dictamen del informe: la última convocatoria «Dictaminada», o null. */
    public Convocatoria dictamen(Informe i) throws ErrorSistema {
        try {
            for (Convocatoria c : InformeDAO.convocatorias()) {                 // de la más reciente a la más antigua
                if (c.idInforme() == i.id() && c.estado().equals("Dictaminada")) return c;
            }
            return null;
        } catch (SQLException e) {
            throw new ErrorSistema("E-1701", e);
        }
    }

    public static boolean favorable(Convocatoria d) {
        return d != null && (d.sentido().equals("Favorable") || d.sentido().equals("Favorable con observaciones"));
    }

    public List<Balance> tablas(Informe i) throws ErrorSistema {
        return new CtrlElaborarInforme().tablasGuardadas(i);
    }

    /**
     * VR-02 (RN-14): para cada concepto, la suma de los partes verificados incluidos debe coincidir con el total
     * consolidado que calcula la base. Devuelve la lista de diferencias (vacía si coincide).
     */
    public List<String> diferencias(Informe i) throws ErrorSistema {
        try {
            List<Integer> ids = InformeDAO.incluidos(i.id());
            List<Parte> partes = new ArrayList<>();
            List<Renglon> renglones = new ArrayList<>();
            for (Parte p : InformeDAO.verificados(i.anioInicio(), i.anioMeta())) {
                if (ids.contains(p.id())) {
                    partes.add(p);
                    renglones.addAll(ParteDAO.renglones(p.id()));
                }
            }
            if (partes.isEmpty()) return List.of();
            return CtrlValidarDatos.suma(partes, renglones, "").mensajes();
        } catch (SQLException e) {
            throw new ErrorSistema("E-1701", e);
        }
    }

    public record Generado(String numero, String archivo, byte[] pdf, String error) {}

    /** Pasos 11 y 17 a 20: vuelve a comprobar el estado y el dictamen y genera (o devuelve) DOC-17-01. */
    public Generado generar(Informe informe, String usuario) throws ErrorSistema {
        Convocatoria d = dictamen(informe);
        List<Balance> tablas = tablas(informe);
        try {
            return Conexion.transaccion(usuario, con -> {
                String estado = InformeDAO.bloquear(con, informe.id());
                if (!"Avalado".equals(estado) || !favorable(d)) {
                    return new Generado(null, null, null, Mensajes.texto("MSG-17-02"));
                }
                String numero = InformeDAO.oficial(con, informe.id());           // VR-03: si ya tenía, el mismo número
                Informe oficial = InformeDAO.informe(con, informe.id());
                byte[] pdf = InformeOficial.pdf(oficial, tablas, d);
                String archivo = numero + ".pdf";
                DocumentoDAO.insertarDe(con, "id_informe", "DOC-17-01", numero, informe.id(), archivo, "PDF", pdf, usuario);
                return new Generado(numero, archivo, pdf, null);
            });
        } catch (SQLException e) {
            throw new ErrorSistema("E-1702", e);
        }
    }
}
