package alimentoanimal.servicios;

import alimentoanimal.app.Configuracion;

import java.util.List;

/**
 * Actor externo «Directorio Activo de la empresa» (sección 1.1). Valida usuario y contraseña y
 * devuelve el nombre para mostrar y los grupos de la cuenta. El sistema no crea, cambia ni
 * desbloquea cuentas: solo consulta.
 */
public interface DirectorioActivo {

    /** Respuesta del DA a un intento de autenticación (pasos 12 a 16 de CUS-32/33). */
    enum Estado { CORRECTO, CREDENCIALES_INVALIDAS, CUENTA_BLOQUEADA, CONTRASENA_VENCIDA, NO_DISPONIBLE }

    record Respuesta(Estado estado, String nombre, List<String> grupos, String codigoError) {

        static Respuesta de(Estado estado) {
            return new Respuesta(estado, null, List.of(), null);
        }

        static Respuesta noDisponible(String codigo) {
            return new Respuesta(Estado.NO_DISPONIBLE, null, List.of(), codigo);
        }
    }

    /**
     * Valida las credenciales. La contraseña solo viaja en esta consulta: quien llama la borra
     * al recibir la respuesta y nunca se guarda (paso 10).
     */
    Respuesta autenticar(String usuario, char[] contrasena);

    /** El DA de la instalación según config.properties: LDAP (real) o SIMULADO (desarrollo). */
    static DirectorioActivo deLaInstalacion() {
        return "SIMULADO".equalsIgnoreCase(Configuracion.texto("da.modo"))
                ? new DirectorioActivoSimulado()
                : new DirectorioActivoLdap();
    }
}
