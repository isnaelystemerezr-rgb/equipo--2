package alimentoanimal.control;

import alimentoanimal.app.Configuracion;
import alimentoanimal.app.Sesion;
import alimentoanimal.datos.RegistroAccesoDAO;
import alimentoanimal.entidad.Rol;
import alimentoanimal.interfaz.comun.Formato;
import alimentoanimal.interfaz.comun.Mensajes;
import alimentoanimal.servicios.DirectorioActivo;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Arrays;

/**
 * CUS-32 Autenticar especialista y CUS-33 Autenticar coordinador. Son el mismo flujo con distinto rol,
 * grupo del DA y numeración de campos y mensajes (2.xx / MSG-32 para el Especialista,
 * 3.xx / MSG-33 para el Coordinador).
 */
public class CtrlAutenticar {

    /** Patrón de VR-01. */
    private static final String PATRON_USUARIO = "^[A-Za-z0-9._-]{1,64}(@[A-Za-z0-9.-]+)?$";

    /** Cómo terminó la consulta al Directorio Activo (pasos 12 a 19). */
    public enum Resultado {
        CREDENCIALES_INVALIDAS, CUENTA_BLOQUEADA, CONTRASENA_VENCIDA, SIN_GRUPO, DA_NO_DISPONIBLE,
        /** Credenciales y grupo correctos y la cuenta ya tiene otra sesión abierta: VEN-32-05. */
        SESION_EN_OTRO_LUGAR,
        /** Credenciales y grupo correctos: se puede abrir la sesión. */
        LISTA
    }

    /** Resultado y el texto que lo acompaña en pantalla (mensaje o fecha de la otra sesión). */
    public record Salida(Resultado resultado, String texto) {}

    private final Rol rol;
    private final DirectorioActivo directorio;
    private int intentosFallidos;            // VR-06: solo los consecutivos de esta pantalla
    private String usuarioValidado;
    private String nombreValidado;

    public CtrlAutenticar(Rol rol, DirectorioActivo directorio) {
        this.rol = rol;
        this.directorio = directorio;
    }

    private String campo(int n) {
        return (rol == Rol.ESPECIALISTA ? "2.0" : "3.0") + n;
    }

    private String msg(int n) {
        return String.format("MSG-%s-%02d", rol.cus, n);
    }

    /** Pasos 7 a 9: completos y con el patrón; si hay errores no se consulta al DA. */
    public Errores validar(String usuario, char[] contrasena) {
        Errores e = new Errores();
        String u = Formato.texto(usuario);
        if (u.isEmpty()) {
            e.agregar(campo(1), Mensajes.texto(msg(1)));
        } else if (!u.matches(PATRON_USUARIO)) {
            e.agregar(campo(1), Mensajes.texto(msg(3), "n", intentosFallidos));
        }
        if (contrasena.length == 0) {
            e.agregar(campo(2), Mensajes.texto(msg(2)));
        }
        return e;
    }

    /**
     * Pasos 10 a 19. Consulta al DA (se ejecuta fuera del hilo de la interfaz porque puede tardar
     * hasta la espera máxima), anota cada intento fallido en registro_acceso y comprueba el grupo
     * y la sesión única. Borra la contraseña al terminar.
     */
    public Salida consultar(String usuario, char[] contrasena) throws ErrorSistema {
        String u = Formato.texto(usuario).toLowerCase();
        DirectorioActivo.Respuesta r;
        try {
            r = directorio.autenticar(u, contrasena);
        } finally {
            Arrays.fill(contrasena, '\0');
        }
        try {
            switch (r.estado()) {
                case NO_DISPONIBLE:
                    RegistroAccesoDAO.intento(u, rol.nombre, "DA no disponible");
                    return new Salida(Resultado.DA_NO_DISPONIBLE, Mensajes.texto(msg(6), "id", r.codigoError()));
                case CREDENCIALES_INVALIDAS:
                    intentosFallidos++;
                    RegistroAccesoDAO.intento(u, rol.nombre, "Credenciales invalidas");
                    return new Salida(Resultado.CREDENCIALES_INVALIDAS,
                            Mensajes.texto(msg(3), "n", intentosFallidos));
                case CUENTA_BLOQUEADA:
                    RegistroAccesoDAO.intento(u, rol.nombre, "Cuenta bloqueada");
                    return new Salida(Resultado.CUENTA_BLOQUEADA, Mensajes.texto(msg(4)));
                case CONTRASENA_VENCIDA:
                    RegistroAccesoDAO.intento(u, rol.nombre, "Contrasena vencida");
                    return new Salida(Resultado.CONTRASENA_VENCIDA, null);
                default:
                    break;
            }
            // Pasos 16-18: el rol sale únicamente del grupo del DA (VR-04).
            String grupo = Configuracion.texto(rol.claveGrupo);
            if (r.grupos().stream().noneMatch(grupo::equalsIgnoreCase)) {
                RegistroAccesoDAO.intento(u, rol.nombre, "Sin grupo");
                return new Salida(Resultado.SIN_GRUPO, Mensajes.texto(msg(5)));
            }
            usuarioValidado = u;
            nombreValidado = r.nombre();
            // Paso 19: una sola sesión por cuenta (VR-05).
            LocalDateTime otra = RegistroAccesoDAO.sesionAbierta(u);
            if (otra != null) {
                return new Salida(Resultado.SESION_EN_OTRO_LUGAR, Formato.fechaHora(otra));
            }
            return new Salida(Resultado.LISTA, null);
        } catch (SQLException e) {
            throw new ErrorSistema("E-" + rol.cus + "01", e);
        }
    }

    /**
     * Pasos 20-21: abre la sesión y la anota en registro_acceso. Con {@code cerrarOtra} invalida
     * antes la otra sesión de la cuenta («Cerrar la otra y continuar» de VEN-32-05).
     */
    public void abrirSesion(boolean cerrarOtra) throws ErrorSistema {
        try {
            long id = RegistroAccesoDAO.abrir(usuarioValidado, rol.nombre, cerrarOtra);
            Sesion.abrir(usuarioValidado, nombreValidado, rol, id);
            intentosFallidos = 0;
        } catch (SQLException e) {
            throw new ErrorSistema("E-" + rol.cus + "02", e);
        }
    }
}
