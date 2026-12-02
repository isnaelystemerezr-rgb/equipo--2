package alimentoanimal.servicios;

import alimentoanimal.app.Configuracion;

import java.util.Arrays;
import java.util.List;

/**
 * Directorio Activo simulado, solo para desarrollo y demostración sin servidor de dominio.
 * Las cuentas se definen en config.properties (da.simulado.cuentas). Responde igual que el real:
 * correcto, credenciales inválidas, cuenta bloqueada o contraseña vencida.
 */
public class DirectorioActivoSimulado implements DirectorioActivo {

    @Override
    public Respuesta autenticar(String usuario, char[] contrasena) {
        String nombreCuenta = usuario.contains("@") ? usuario.substring(0, usuario.indexOf('@')) : usuario;
        for (String cuenta : Configuracion.texto("da.simulado.cuentas").split(";")) {
            String[] c = cuenta.split("\\|");
            if (c.length == 5 && c[0].trim().equalsIgnoreCase(nombreCuenta)) {
                if (!Arrays.equals(c[1].trim().toCharArray(), contrasena)) {
                    return Respuesta.de(Estado.CREDENCIALES_INVALIDAS);
                }
                switch (c[4].trim()) {
                    case "BLOQUEADA": return Respuesta.de(Estado.CUENTA_BLOQUEADA);
                    case "VENCIDA": return Respuesta.de(Estado.CONTRASENA_VENCIDA);
                    default: return new Respuesta(Estado.CORRECTO, c[2].trim(), List.of(c[3].trim()), null);
                }
            }
        }
        return Respuesta.de(Estado.CREDENCIALES_INVALIDAS);
    }
}
