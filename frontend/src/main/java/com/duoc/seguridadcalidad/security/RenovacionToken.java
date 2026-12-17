package com.duoc.seguridadcalidad.security;

import com.duoc.seguridadcalidad.backend.BackendClient;
import com.duoc.seguridadcalidad.backend.Dtos.LoginResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.client.RestClientException;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.WebUtils;

/**
 * Renueva el token JWT de la sesion cuando le quedan menos de 10 minutos, mientras la persona sigue usando el sitio.
 * Si el backend ya no lo acepta (vencio por inactividad, se cerro la sesion o paso el maximo de horas), se cierra la
 * sesion web y se pide ingresar de nuevo. Las peticiones de una misma sesion renuevan de a una, y la que llega despues
 * usa el token que ya dejo la primera (el anterior queda revocado en el backend).
 */
public class RenovacionToken extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger("seguridad");

    /** Se renueva cuando quedan menos de estos minutos. */
    static final Duration MARGEN = Duration.ofMinutes(10);

    private final BackendClient backend;
    private final HttpSessionSecurityContextRepository repositorio = new HttpSessionSecurityContextRepository();
    private final Clock reloj;

    public RenovacionToken(BackendClient backend) {
        this(backend, Clock.systemUTC());
    }

    RenovacionToken(BackendClient backend, Clock reloj) {
        this.backend = backend;
        this.reloj = reloj;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        HttpSession sesionHttp = request.getSession(false);
        if (sesionHttp != null && auth != null && auth.getPrincipal() instanceof SesionUsuario sesion
                && porVencer(sesion)) {
            boolean vigente;
            synchronized (WebUtils.getSessionMutex(sesionHttp)) {
                vigente = renovar(sesion, auth, request, response, sesionHttp);
            }
            if (!vigente) {
                cerrarSesion(request);
                response.sendRedirect(request.getContextPath() + "/login?expirada");
                return;
            }
        }
        chain.doFilter(request, response);
    }

    boolean porVencer(SesionUsuario sesion) {
        return sesion.renovable() && sesion.expiraEn() != null
                && sesion.expiraEn().minus(MARGEN).isBefore(reloj.instant());
    }

    /** Devuelve false si la sesion ya no tiene un token valido. */
    private boolean renovar(SesionUsuario sesion, Authentication auth, HttpServletRequest request,
                            HttpServletResponse response, HttpSession sesionHttp) {
        // Otra peticion de esta misma sesion pudo renovar mientras esta esperaba: se usa ese token
        Authentication guardada = autenticacionGuardada(sesionHttp);
        if (guardada != null && guardada.getPrincipal() instanceof SesionUsuario otra && !porVencer(otra)) {
            usar(guardada, request, response);
            return true;
        }
        Optional<LoginResponse> nuevo;
        try {
            nuevo = backend.renovar(sesion.token());
        } catch (RestClientException e) {
            // Backend sin respuesta: se sigue con el token actual y se reintenta en la siguiente peticion
            log.warn("No se pudo renovar el token: {}", e.getClass().getSimpleName());
            return true;
        }
        if (nuevo.isEmpty()) {
            if (sesion.expiraEn().isAfter(reloj.instant())) {
                // El backend no lo renueva (la sesion llego a su maximo de horas o se corto) pero el token todavia
                // no vence: se sigue con el hasta que el backend lo rechace, sin volver a pedir uno nuevo
                var igual = new UsernamePasswordAuthenticationToken(sesion.sinRenovacion(), null, auth.getAuthorities());
                igual.setDetails(auth.getDetails());
                usar(igual, request, response);
                return true;
            }
            log.info("Sesion vencida, se pide ingresar de nuevo: usuario={}", sesion.getName());
            return false;
        }
        LoginResponse r = nuevo.get();
        SesionUsuario renovada = new SesionUsuario(r.username(), r.nombre(), r.rol(), r.token(),
                reloj.instant().plusSeconds(r.expiraEnSegundos()));
        var autoridades = List.of(new SimpleGrantedAuthority("ROLE_" + r.rol()));
        var nueva = new UsernamePasswordAuthenticationToken(renovada, null, autoridades);
        nueva.setDetails(auth.getDetails());
        usar(nueva, request, response);
        log.info("Token renovado: usuario={}", renovada.getName());
        return true;
    }

    private void usar(Authentication auth, HttpServletRequest request, HttpServletResponse response) {
        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(auth);
        SecurityContextHolder.setContext(contexto);
        repositorio.saveContext(contexto, request, response);
    }

    private static Authentication autenticacionGuardada(HttpSession sesionHttp) {
        Object valor = sesionHttp.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
        return valor instanceof SecurityContext contexto ? contexto.getAuthentication() : null;
    }

    private static void cerrarSesion(HttpServletRequest request) {
        HttpSession sesionHttp = request.getSession(false);
        if (sesionHttp != null) {
            sesionHttp.invalidate();
        }
        SecurityContextHolder.clearContext();
    }
}
