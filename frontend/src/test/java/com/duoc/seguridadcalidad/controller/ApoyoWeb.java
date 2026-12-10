package com.duoc.seguridadcalidad.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;

import com.duoc.seguridadcalidad.config.WebConfig;
import com.duoc.seguridadcalidad.config.WebSecurityConfig;
import com.duoc.seguridadcalidad.security.CustomAuthenticationProvider;
import com.duoc.seguridadcalidad.security.SesionUsuario;
import java.util.List;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Configuracion comun de los @WebMvcTest: la cadena de seguridad real del sitio (rutas, roles y CSRF) y
 * sesiones con el mismo principal que deja el login, para que cada controlador reciba su token.
 */
@TestConfiguration
@Import({WebSecurityConfig.class, CustomAuthenticationProvider.class, WebConfig.class})
public class ApoyoWeb {

    /** Sesion de un usuario con el rol indicado; su token es "jwt-" + usuario. */
    public static RequestPostProcessor sesion(String usuario, String rol) {
        var principal = new SesionUsuario(usuario, usuario, rol, "jwt-" + usuario);
        return authentication(new UsernamePasswordAuthenticationToken(principal, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + rol))));
    }

    public static RequestPostProcessor usuario(String usuario) {
        return sesion(usuario, "USER");
    }

    public static RequestPostProcessor admin() {
        return sesion("admin", "ADMIN");
    }
}
