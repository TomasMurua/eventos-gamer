package com.duoc.seguridadcalidad.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.backend.BackendClient;
import com.duoc.seguridadcalidad.backend.Dtos.LoginResponse;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.authentication.WebAuthenticationDetails;

@ExtendWith(OutputCaptureExtension.class)
class CustomAuthenticationProviderTest {

    static final LoginResponse ANA = new LoginResponse("jwt-ana", "Bearer", 1800, "ana", "Ana Rojas", "USER");

    private final BackendClient backend = mock(BackendClient.class);
    private final CustomAuthenticationProvider proveedor = new CustomAuthenticationProvider(backend);

    static UsernamePasswordAuthenticationToken intento(String usuario, Object clave, Object detalles) {
        UsernamePasswordAuthenticationToken token = UsernamePasswordAuthenticationToken.unauthenticated(usuario, clave);
        token.setDetails(detalles);
        return token;
    }

    @Test
    void loginCorrectoGuardaElTokenEnLaSesionYDescartaLaContrasena() {
        when(backend.login("ana@eventosgamer.cl", "Gamer2026!", "203.0.113.7")).thenReturn(Optional.of(ANA));

        Authentication resultado = proveedor.authenticate(intento("ana@eventosgamer.cl", "Gamer2026!",
                new WebAuthenticationDetails("203.0.113.7", null)));

        assertThat(resultado.isAuthenticated()).isTrue();
        assertThat(resultado.getCredentials()).isNull();
        assertThat(resultado.getName()).isEqualTo("ana");
        assertThat(resultado.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_USER");
        assertThat(resultado.getPrincipal()).isInstanceOfSatisfying(SesionUsuario.class, s -> {
            assertThat(s.nombre()).isEqualTo("Ana Rojas");
            assertThat(s.rol()).isEqualTo("USER");
            assertThat(s.token()).isEqualTo("jwt-ana");
            // El token del login dura 1800 segundos: la sesion sabe cuando renovarlo
            assertThat(s.expiraEn()).isBetween(java.time.Instant.now().plusSeconds(1700),
                    java.time.Instant.now().plusSeconds(1800));
        });
    }

    @Test
    void elRolQueDevuelveLaApiDefineLaAutoridad() {
        when(backend.login(anyString(), anyString(), any())).thenReturn(Optional.of(
                new LoginResponse("jwt-admin", "Bearer", 1800, "admin", "Admin", "ADMIN")));

        Authentication resultado = proveedor.authenticate(intento("admin", "Admin2026!", null));

        assertThat(resultado.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN");
    }

    @Test
    void sinDetallesWebNoSeInventaUnaIp() {
        when(backend.login("ana", "Gamer2026!", null)).thenReturn(Optional.of(ANA));

        proveedor.authenticate(intento("ana", "Gamer2026!", "detalle de otro tipo"));

        verify(backend).login("ana", "Gamer2026!", null);
    }

    @Test
    void sinContrasenaSeEnviaUnTextoVacio() {
        when(backend.login("ana", "", null)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> proveedor.authenticate(intento("ana", null, null)))
                .isInstanceOf(BadCredentialsException.class);
        verify(backend).login("ana", "", null);
    }

    @Test
    void credencialesRechazadasLanzanUnErrorGenerico() {
        when(backend.login(anyString(), anyString(), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> proveedor.authenticate(intento("ana", "incorrecta", null)))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Usuario o contraseña incorrectos");
    }

    @Test
    void elLogDeUnLoginFallidoNoTraeLaContrasenaNiSaltosDeLinea(CapturedOutput salida) {
        when(backend.login(anyString(), anyString(), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> proveedor.authenticate(intento("ana\r\nLogin web exitoso: usuario=admin",
                "ClaveSecreta123", new WebAuthenticationDetails("203.0.113.7", null))))
                .isInstanceOf(BadCredentialsException.class);

        assertThat(salida.getAll())
                .contains("Login web rechazado: usuario=ana__Login web exitoso: usuario=admin ip=203.0.113.7")
                .doesNotContain("ClaveSecreta123");
    }

    @Test
    void elLogDeUnLoginExitosoNoTraeElToken(CapturedOutput salida) {
        when(backend.login(anyString(), anyString(), any())).thenReturn(Optional.of(ANA));

        proveedor.authenticate(intento("ana", "Gamer2026!", new WebAuthenticationDetails("203.0.113.7", null)));

        assertThat(salida.getAll())
                .contains("Login web exitoso: usuario=ana ip=203.0.113.7")
                .doesNotContain("jwt-ana")
                .doesNotContain("Gamer2026!");
    }

    @Test
    void soloAtiendeLoginConUsuarioYContrasena() {
        assertThat(proveedor.supports(UsernamePasswordAuthenticationToken.class)).isTrue();
        assertThat(proveedor.supports(TestingAuthenticationToken.class)).isFalse();
        assertThat(proveedor.supports(AnonymousAuthenticationToken.class)).isFalse();
    }

    @Test
    void paraLogReemplazaCaracteresDeControl() {
        assertThat(CustomAuthenticationProvider.paraLog("ana\r\nadmin\t\u0000")).isEqualTo("ana__admin__");
    }

    @Test
    void paraLogRecortaLosTextosLargos() {
        assertThat(CustomAuthenticationProvider.paraLog("a".repeat(40))).isEqualTo("a".repeat(40));
        assertThat(CustomAuthenticationProvider.paraLog("a".repeat(41))).isEqualTo("a".repeat(40) + "...");
    }
}
