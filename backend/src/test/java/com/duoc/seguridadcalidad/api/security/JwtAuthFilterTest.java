package com.duoc.seguridadcalidad.api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.api.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.FilterChain;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class JwtAuthFilterTest {

    final JwtService jwt = new JwtService(JwtServiceTest.SECRETO, 30, 12);

    final TokensRevocados revocados = new TokensRevocados();

    @Mock
    UsuarioRepository usuarios;

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    Authentication filtrar(String header) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/usuarios/me");
        if (header != null) {
            request.addHeader("Authorization", header);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        new JwtAuthFilter(jwt, usuarios, revocados).doFilter(request, response, chain);
        // La cadena siempre sigue: el filtro solo decide si hay usuario autenticado
        verify(chain).doFilter(request, response);
        return SecurityContextHolder.getContext().getAuthentication();
    }

    @Test
    void autenticaConElRolDeLaBaseDeDatos() throws Exception {
        Usuario ana = new Usuario("ana", "ana@correo.cl", "Ana", "hash", "USER");
        String token = jwt.generar(ana);
        // El rol cambio despues de emitir el token: manda la base de datos
        ana.setRol("ADMIN");
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));

        Authentication auth = filtrar("Bearer " + token);

        assertThat(auth.getName()).isEqualTo("ana");
        assertThat(auth.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_ADMIN");
    }

    @Test
    void sinHeaderOConOtroEsquemaNoAutentica() throws Exception {
        assertThat(filtrar(null)).isNull();
        assertThat(filtrar("Basic YW5hOmNsYXZl")).isNull();
        assertThat(filtrar("Bearer token-invalido")).isNull();
    }

    @Test
    void cuentaDesactivadaOInexistenteNoAutentica() throws Exception {
        Usuario ana = new Usuario("ana", "ana@correo.cl", "Ana", "hash", "USER");
        String token = jwt.generar(ana);
        ana.setActivo(false);
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        assertThat(filtrar("Bearer " + token)).isNull();

        when(usuarios.findByUsername("ana")).thenReturn(Optional.empty());
        assertThat(filtrar("Bearer " + token)).isNull();
    }

    @Test
    void tokenEmitidoAntesDelCambioDeClaveNoSirve() throws Exception {
        Usuario ana = new Usuario("ana", "ana@correo.cl", "Ana", "hash", "USER");
        String token = jwt.generar(ana);
        ana.cambiarClave("otro", LocalDateTime.now(ZoneOffset.UTC).plusSeconds(2));
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        assertThat(filtrar("Bearer " + token)).isNull();
    }

    @Test
    void rechazaLosTokensEmitidosEnElMismoSegundoDelCambioDeClave() {
        Usuario u = new Usuario("ana", "ana@correo.cl", "Ana", "hash", "USER");
        Instant cambio = Instant.parse("2026-12-07T13:00:00Z");
        Claims mismoSegundo = Jwts.claims().issuedAt(Date.from(cambio)).build();
        Claims antes = Jwts.claims().issuedAt(Date.from(cambio.minusSeconds(1))).build();
        Claims siguiente = Jwts.claims().issuedAt(Date.from(cambio.plusSeconds(1))).build();
        Claims sinFecha = Jwts.claims().build();

        // Sin cambio de clave cualquier token sirve
        assertThat(JwtAuthFilter.emitidoDespuesDelCambioDeClave(sinFecha, u)).isTrue();

        u.cambiarClave("hash2", LocalDateTime.ofInstant(cambio.plusMillis(400), ZoneOffset.UTC));
        // El token de las 13:00:00 pudo emitirse antes del cambio de las 13:00:00.4: no se puede saber, se rechaza
        assertThat(JwtAuthFilter.emitidoDespuesDelCambioDeClave(mismoSegundo, u)).isFalse();
        assertThat(JwtAuthFilter.emitidoDespuesDelCambioDeClave(antes, u)).isFalse();
        assertThat(JwtAuthFilter.emitidoDespuesDelCambioDeClave(siguiente, u)).isTrue();
        assertThat(JwtAuthFilter.emitidoDespuesDelCambioDeClave(sinFecha, u)).isFalse();
    }

    @Test
    void tokenRevocadoNoAutentica() throws Exception {
        Usuario ana = new Usuario("ana", "ana@correo.cl", "Ana", "hash", "USER");
        String token = jwt.generar(ana);
        var claims = jwt.validar(token).orElseThrow();
        revocados.revocarSesion(claims.get(JwtService.SESION, String.class), claims.getExpiration().toInstant());

        assertThat(filtrar("Bearer " + token)).isNull();
        // Ni siquiera se consulta la base de datos
        org.mockito.Mockito.verifyNoInteractions(usuarios);
    }
}
