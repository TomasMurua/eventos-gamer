package com.duoc.seguridadcalidad.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.backend.BackendClient;
import com.duoc.seguridadcalidad.backend.Dtos.LoginResponse;
import jakarta.servlet.FilterChain;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.client.ResourceAccessException;

class RenovacionTokenTest {

    static final Instant AHORA = Instant.parse("2026-12-17T22:00:00Z");

    final BackendClient backend = mock(BackendClient.class);
    final RenovacionToken filtro = new RenovacionToken(backend, Clock.fixed(AHORA, ZoneOffset.UTC));
    final FilterChain chain = mock(FilterChain.class);
    final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/perfil");
    final MockHttpServletResponse response = new MockHttpServletResponse();
    final MockHttpSession sesionHttp = new MockHttpSession();

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    static Authentication auth(String token, Instant expira) {
        var principal = new SesionUsuario("ana", "Ana", "USER", token, expira);
        return new UsernamePasswordAuthenticationToken(principal, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
    }

    void conSesion(Authentication auth) {
        request.setSession(sesionHttp);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    SesionUsuario actual() {
        return (SesionUsuario) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    @Test
    void conTiempoDeSobraNoLlamaAlBackend() throws Exception {
        conSesion(auth("jwt-1", AHORA.plusSeconds(1200)));
        filtro.doFilter(request, response, chain);
        verify(chain).doFilter(request, response);
        verifyNoInteractions(backend);
    }

    @Test
    void sinSesionSinUsuarioOSinHoraDeVencimientoNoRenueva() throws Exception {
        filtro.doFilter(request, response, chain);
        SecurityContextHolder.getContext().setAuthentication(auth("jwt-1", AHORA.plusSeconds(60)));
        filtro.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), chain);
        conSesion(new UsernamePasswordAuthenticationToken(new SesionUsuario("ana", "Ana", "USER", "jwt-1"), null,
                List.of()));
        filtro.doFilter(request, response, chain);
        verifyNoInteractions(backend);
    }

    @Test
    void renuevaCuandoQuedanMenosDeDiezMinutosYGuardaLaSesion() throws Exception {
        conSesion(auth("jwt-1", AHORA.plusSeconds(300)));
        when(backend.renovar("jwt-1"))
                .thenReturn(Optional.of(new LoginResponse("jwt-2", "Bearer", 1800, "ana", "Ana", "USER")));

        filtro.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        assertThat(actual().token()).isEqualTo("jwt-2");
        assertThat(actual().expiraEn()).isEqualTo(AHORA.plusSeconds(1800));
        SecurityContext guardado = (SecurityContext) sesionHttp
                .getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
        assertThat(((SesionUsuario) guardado.getAuthentication().getPrincipal()).token()).isEqualTo("jwt-2");
    }

    @Test
    void usaElTokenQueYaRenovoOtraPeticionDeLaMismaSesion() throws Exception {
        conSesion(auth("jwt-1", AHORA.plusSeconds(300)));
        sesionHttp.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                new SecurityContextImpl(auth("jwt-2", AHORA.plusSeconds(1800))));

        filtro.doFilter(request, response, chain);

        verify(backend, never()).renovar(any());
        assertThat(actual().token()).isEqualTo("jwt-2");
    }

    @Test
    void siNoLoRenuevaPeroTodaviaValeSigueSinPedirOtro() throws Exception {
        conSesion(auth("jwt-1", AHORA.plusSeconds(300)));
        when(backend.renovar("jwt-1")).thenReturn(Optional.empty());

        filtro.doFilter(request, response, chain);
        filtro.doFilter(request, response, chain);

        verify(chain, times(2)).doFilter(request, response);
        assertThat(actual().token()).isEqualTo("jwt-1");
        assertThat(actual().renovable()).isFalse();
        verify(backend, times(1)).renovar("jwt-1");
        assertThat(sesionHttp.isInvalid()).isFalse();
    }

    @Test
    void siElBackendRechazaElTokenCierraLaSesion() throws Exception {
        conSesion(auth("jwt-1", AHORA.minusSeconds(5)));
        when(backend.renovar("jwt-1")).thenReturn(Optional.empty());

        filtro.doFilter(request, response, chain);

        assertThat(response.getRedirectedUrl()).isEqualTo("/login?expirada");
        assertThat(sesionHttp.isInvalid()).isTrue();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void conElBackendCaidoSigueConElTokenActual() throws Exception {
        conSesion(auth("jwt-1", AHORA.plusSeconds(300)));
        when(backend.renovar("jwt-1")).thenThrow(new ResourceAccessException("sin conexion"));

        filtro.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        assertThat(actual().token()).isEqualTo("jwt-1");
    }

    @Test
    void elConstructorPublicoUsaElRelojDelSistema() {
        RenovacionToken real = new RenovacionToken(backend);
        assertThat(real.porVencer(new SesionUsuario("ana", "Ana", "USER", "t", Instant.now().plusSeconds(60))))
                .isTrue();
        assertThat(real.porVencer(new SesionUsuario("ana", "Ana", "USER", "t", Instant.now().plusSeconds(3600))))
                .isFalse();
    }

    @Test
    void siLaSesionGuardadaTambienEstaPorVencerLlamaAlBackend() throws Exception {
        conSesion(auth("jwt-1", AHORA.plusSeconds(300)));
        sesionHttp.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                new SecurityContextImpl(auth("jwt-1", AHORA.plusSeconds(300))));
        when(backend.renovar("jwt-1"))
                .thenReturn(Optional.of(new LoginResponse("jwt-3", "Bearer", 1800, "ana", "Ana", "USER")));

        filtro.doFilter(request, response, chain);

        assertThat(actual().token()).isEqualTo("jwt-3");
    }

    @Test
    void ignoraLoQueNoSeaUnaSesionDeLjcs() throws Exception {
        conSesion(auth("jwt-1", AHORA.plusSeconds(300)));
        sesionHttp.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, "otra cosa");
        when(backend.renovar("jwt-1"))
                .thenReturn(Optional.of(new LoginResponse("jwt-2", "Bearer", 1800, "ana", "Ana", "USER")));
        filtro.doFilter(request, response, chain);
        assertThat(actual().token()).isEqualTo("jwt-2");

        sesionHttp.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                new SecurityContextImpl(new UsernamePasswordAuthenticationToken("otro", null, List.of())));
        conSesion(auth("jwt-2", AHORA.plusSeconds(300)));
        when(backend.renovar("jwt-2"))
                .thenReturn(Optional.of(new LoginResponse("jwt-4", "Bearer", 1800, "ana", "Ana", "USER")));
        filtro.doFilter(request, response, chain);
        assertThat(actual().token()).isEqualTo("jwt-4");

        // Un usuario autenticado de otra forma (no por el login del sitio) no se toca
        conSesion(new UsernamePasswordAuthenticationToken("otro", null, List.of()));
        filtro.doFilter(request, response, chain);
        verify(backend, never()).renovar("otro");
    }
}
