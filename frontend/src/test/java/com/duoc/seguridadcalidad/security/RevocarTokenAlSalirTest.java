package com.duoc.seguridadcalidad.security;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.duoc.seguridadcalidad.backend.BackendClient;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.http.HttpStatus;

class RevocarTokenAlSalirTest {

    final BackendClient backend = mock(BackendClient.class);
    final RevocarTokenAlSalir handler = new RevocarTokenAlSalir(backend);

    @Test
    void revocaElTokenDeLaSesion() {
        var auth = new UsernamePasswordAuthenticationToken(new SesionUsuario("ana", "Ana", "USER", "jwt-ana"), null,
                List.of());
        handler.logout(new MockHttpServletRequest(), new MockHttpServletResponse(), auth);
        verify(backend).salir("jwt-ana");
    }

    @Test
    void siElBackendFallaLaSesionSeCierraIgual() {
        doThrow(HttpClientErrorException.create(HttpStatus.UNAUTHORIZED, "", null, null, null))
                .when(backend).salir("jwt-vencido");
        var auth = new UsernamePasswordAuthenticationToken(new SesionUsuario("ana", "Ana", "USER", "jwt-vencido"),
                null, List.of());
        handler.logout(new MockHttpServletRequest(), new MockHttpServletResponse(), auth);
        verify(backend).salir("jwt-vencido");
    }

    @Test
    void sinSesionDeLjcsNoHaceNada() {
        handler.logout(new MockHttpServletRequest(), new MockHttpServletResponse(), null);
        handler.logout(new MockHttpServletRequest(), new MockHttpServletResponse(),
                new TestingAuthenticationToken("otro", null));
        verifyNoInteractions(backend);
    }
}
