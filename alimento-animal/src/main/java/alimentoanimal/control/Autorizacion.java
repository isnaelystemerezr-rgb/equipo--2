package alimentoanimal.control;

import alimentoanimal.app.Sesion;
import alimentoanimal.datos.RegistroAccesoDAO;
import alimentoanimal.entidad.Rol;

import java.sql.SQLException;

/**
 * Control de acceso por rol: CUS-01, 02 y 12 son del grupo Especialista (CA-17, V-G); CUS-20 y CUS-26,
 * del Coordinador (VR-01). El rol es el que se leyó del DA al autenticar. Un acceso sin el rol se anota
 * en registro_acceso («Acceso denegado» con la opción intentada) y la pantalla muestra su ventana de
 * «sin permiso».
 */
public final class Autorizacion {

    private Autorizacion() {}

    public static boolean coordinador(String opcion) {
        return tieneRol(Rol.COORDINADOR, opcion);
    }

    public static boolean tieneRol(Rol requerido, String opcion) {
        if (Sesion.rol() == requerido) {
            return true;
        }
        try {
            RegistroAccesoDAO.denegado(Sesion.usuario(), Sesion.rol().nombre, opcion);
        } catch (SQLException e) {
            System.err.println("No se pudo anotar el acceso denegado: " + e);
        }
        return false;
    }
}
