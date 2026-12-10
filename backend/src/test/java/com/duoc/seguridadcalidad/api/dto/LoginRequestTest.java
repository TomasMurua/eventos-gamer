package com.duoc.seguridadcalidad.api.dto;

import static com.duoc.seguridadcalidad.api.dto.Validacion.camposInvalidos;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class LoginRequestTest {

    @Test
    void usuarioYClaveObligatoriosConLargoMaximo() {
        assertThat(camposInvalidos(new LoginRequest("ana", "Gamer2026!"))).isEmpty();
        assertThat(camposInvalidos(new LoginRequest(" ", ""))).containsExactlyInAnyOrder("username", "password");
        assertThat(camposInvalidos(new LoginRequest("a".repeat(121), "x".repeat(129))))
                .containsExactlyInAnyOrder("username", "password");
    }
}
