package alimentoanimal.control;

import alimentoanimal.app.Sesion;
import alimentoanimal.datos.Conexion;
import alimentoanimal.datos.DocumentoDAO;
import alimentoanimal.datos.ObjecionDAO;
import alimentoanimal.documentos.AvisoIncumplimiento;
import alimentoanimal.entidad.ParteObjetado;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;

import java.sql.SQLException;
import java.util.List;

/**
 * CUS-07 Registrar incumplimiento de rectificación (especialización de CUS-05). En una transacción marca
 * cada parte «Incumplimiento» con su objeción «Incumplida»; todas reciben el mismo aviso AIN [C10] y se
 * genera un solo DOC-07-01. La paralización de recursos de la entidad (VR-02) es tener un parte en
 * «Incumplimiento»; se levanta al registrar la rectificación (CUS-04, C11). Errores: E-0701/0702.
 */
public class CtrlRegistrarIncumplimiento extends CtrlControlarObjeciones {

    @Override
    protected String cus() {
        return "07";
    }

    /** Pasos 2 a 4. */
    public Apertura abrir(List<ParteObjetado> seleccion) throws ErrorSistema {
        return abrirReservando(seleccion);
    }

    /** Paso 9 (VR-01 de CUS-07 = VR-02 de CUS-05). */
    public static Errores validar(String observacion) {
        Errores e = new Errores();
        if (!observacionValida(observacion)) e.agregar("1.02", Mensajes.texto("MSG-07-01"));
        return e;
    }

    /** El aviso generado, o el parte que cambió de estado (CA-02). */
    public record Registrado(String aviso, int partes, byte[] pdf, String archivo, Cambio cambio) {}

    /** Pasos 14 a 19. */
    public Registrado registrar(List<ParteObjetado> partes, String observacion) throws ErrorSistema {
        String usuario = Sesion.usuario();
        String obs = Formato.texto(observacion);
        try {
            return Conexion.transaccion(usuario, con -> {
                for (ParteObjetado x : partes) {                                         // VR-03 al guardar
                    ObjecionDAO.Estados e = ObjecionDAO.bloquear(con, x.objecion().id());
                    if (!"Objetado".equals(e.parte()) || !"Abierta".equals(e.objecion())) {
                        ParteObjetado actual = ObjecionDAO.deObjecion(con, x.objecion().id());
                        return new Registrado(null, 0, null, null, new Cambio(actual, actual.parte().estadoTexto()));
                    }
                }
                ObjecionDAO.Incumplida inc = null;
                for (ParteObjetado x : partes) {
                    inc = ObjecionDAO.incumplir(con, x.objecion().id(), obs, usuario);
                    Conexion.fijar(con, "app.observaciones", "Objeción " + x.objecion().numero() + " · aviso "
                            + inc.aviso() + ": " + obs);
                    ObjecionDAO.cambiarEstado(con, x.parte().id(), "Incumplimiento");
                }
                byte[] pdf = AvisoIncumplimiento.generar(inc.aviso(), partes, obs, Sesion.nombre() + " (" + usuario + ")", inc.en());
                String archivo = AvisoIncumplimiento.nombreArchivo(inc.aviso());
                DocumentoDAO.insertarDeObjecion(con, "DOC-07-01", inc.aviso(), partes.get(0).objecion().id(), archivo,
                        "PDF", pdf, usuario);
                return new Registrado(inc.aviso(), partes.size(), pdf, archivo, null);
            });
        } catch (SQLException e) {
            throw error(1, e);
        }
    }
}
