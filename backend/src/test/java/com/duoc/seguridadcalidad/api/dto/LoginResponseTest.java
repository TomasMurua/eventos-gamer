package com.duoc.seguridadcalidad.api.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class LoginResponseTest {

    @Test
    void noIncluyeLaContrasena() {
        LoginResponse r = new LoginResponse("token", "Bearer", 1800, "ana", "Ana", "USER");
        assertThat(r.token()).isEqualTo("token");
        assertThat(r.expiraEnSegundos()).isEqualTo(1800);
        assertThat(r.rol()).isEqualTo("USER");
        assertThat(LoginResponse.class.getRecordComponents()).extracting(c -> c.getName())
                .doesNotContain("password", "passwordHash");
    }
}
