package com.duoc.seguridadcalidad.security;

import com.duoc.seguridadcalidad.backend.BackendClient;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.web.client.RestClientException;

/**
 * Al cerrar sesion en el sitio, revoca tambien el token en el backend: si alguien lo hubiera copiado, deja de servir
 * en ese momento y no recien cuando expira.
 */
public class RevocarTokenAlSalir implements LogoutHandler {

    private static final Logger log = LoggerFactory.getLogger("seguridad");

    private final BackendClient backend;

    public RevocarTokenAlSalir(BackendClient backend) {
        this.backend = backend;
    }

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof SesionUsuario sesion) {
            try {
                backend.salir(sesion.token());
                log.info("Token revocado al cerrar sesion: usuario={}", sesion.getName());
            } catch (RestClientException e) {
                // El token ya vencio o el backend no responde: la sesion web se cierra igual
                log.warn("No se pudo revocar el token al cerrar sesion: {}", e.getClass().getSimpleName());
            }
        }
    }
}
