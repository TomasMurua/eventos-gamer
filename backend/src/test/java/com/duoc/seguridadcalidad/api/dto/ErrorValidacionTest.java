package com.duoc.seguridadcalidad.api.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;

class ErrorValidacionTest {

    @Test
    void guardaUnMensajePorCampo() {
        ErrorValidacion e = new ErrorValidacion(400, "Hay datos inválidos", Map.of("email", "correo invalido"));
        assertThat(e.status()).isEqualTo(400);
        assertThat(e.mensaje()).isEqualTo("Hay datos inválidos");
        assertThat(e.errores()).containsEntry("email", "correo invalido");
    }
}
