package alimentoanimal.servicios;

import alimentoanimal.app.Configuracion;

import javax.naming.AuthenticationException;
import javax.naming.Context;
import javax.naming.NamingEnumeration;
import javax.naming.NamingException;
import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;
import javax.naming.directory.SearchControls;
import javax.naming.directory.SearchResult;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Directorio Activo real, por LDAP (JNDI, incluido en Java). Se autentica con la propia cuenta del
 * usuario (usuario@dominio) y lee su nombre para mostrar (displayName) y sus grupos (memberOf).
 * El DA indica la causa de un rechazo con un código en el mensaje («data 52e», «data 775»…).
 */
public class DirectorioActivoLdap implements DirectorioActivo {

    @Override
    public Respuesta autenticar(String usuario, char[] contrasena) {
        int espera = Configuracion.entero("da.espera.segundos");
        ExecutorService hilo = Executors.newSingleThreadExecutor();
        try {
            Future<Respuesta> f = hilo.submit(() -> consultar(usuario, contrasena, espera));
            return f.get(espera, TimeUnit.SECONDS);       // VR-03: espera máxima del DA
        } catch (TimeoutException e) {
            return Respuesta.noDisponible("DA-TIEMPO");
        } catch (Exception e) {
            return Respuesta.noDisponible("DA-" + e.getClass().getSimpleName());
        } finally {
            hilo.shutdownNow();
        }
    }

    private Respuesta consultar(String usuario, char[] contrasena, int espera) {
        String principal = usuario.contains("@") ? usuario : usuario + "@" + Configuracion.texto("da.dominio");
        Hashtable<String, Object> env = new Hashtable<>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.ldap.LdapCtxFactory");
        env.put(Context.PROVIDER_URL, Configuracion.texto("da.url"));
        env.put(Context.SECURITY_AUTHENTICATION, "simple");
        env.put(Context.SECURITY_PRINCIPAL, principal);
        env.put(Context.SECURITY_CREDENTIALS, new String(contrasena));
        env.put("com.sun.jndi.ldap.connect.timeout", String.valueOf(espera * 1000));
        env.put("com.sun.jndi.ldap.read.timeout", String.valueOf(espera * 1000));
        DirContext ctx = null;
        try {
            ctx = new InitialDirContext(env);
            return leerCuenta(ctx, principal);
        } catch (AuthenticationException e) {
            return Respuesta.de(causaDelRechazo(String.valueOf(e.getMessage())));
        } catch (NamingException e) {
            return Respuesta.noDisponible("DA-" + e.getClass().getSimpleName());
        } finally {
            env.remove(Context.SECURITY_CREDENTIALS);
            if (ctx != null) {
                try {
                    ctx.close();
                } catch (NamingException ignorada) {
                    // la conexión ya no se usa
                }
            }
        }
    }

    /** Códigos de rechazo del Directorio Activo de Microsoft. */
    private static Estado causaDelRechazo(String mensaje) {
        if (mensaje.contains("data 533") || mensaje.contains("data 775") || mensaje.contains("data 701")) {
            return Estado.CUENTA_BLOQUEADA;          // deshabilitada, bloqueada o vencida la cuenta
        }
        if (mensaje.contains("data 532") || mensaje.contains("data 773")) {
            return Estado.CONTRASENA_VENCIDA;        // contraseña vencida o que debe cambiarse
        }
        return Estado.CREDENCIALES_INVALIDAS;        // «data 52e» y cualquier otro rechazo
    }

    private static Respuesta leerCuenta(DirContext ctx, String principal) throws NamingException {
        SearchControls sc = new SearchControls();
        sc.setSearchScope(SearchControls.SUBTREE_SCOPE);
        sc.setReturningAttributes(new String[] {"displayName", "memberOf"});
        NamingEnumeration<SearchResult> r = ctx.search(Configuracion.texto("da.base"),
                "(userPrincipalName={0})", new Object[] {principal}, sc);
        String nombre = principal;
        List<String> grupos = new ArrayList<>();
        if (r.hasMore()) {
            Attributes a = r.next().getAttributes();
            if (a.get("displayName") != null) {
                nombre = String.valueOf(a.get("displayName").get());
            }
            Attribute miembro = a.get("memberOf");
            if (miembro != null) {
                for (int i = 0; i < miembro.size(); i++) {
                    grupos.add(nombreDelGrupo(String.valueOf(miembro.get(i))));
                }
            }
        }
        return new Respuesta(Estado.CORRECTO, nombre, grupos, null);
    }

    /** «CN=Especialista,OU=Grupos,DC=empresa,DC=local» → «Especialista». */
    private static String nombreDelGrupo(String dn) {
        String primero = dn.split(",")[0];
        return primero.regionMatches(true, 0, "CN=", 0, 3) ? primero.substring(3) : primero;
    }
}
