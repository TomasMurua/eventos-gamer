package com.duoc.seguridadcalidad.api.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ErrorRespuestaTest {

    @Test
    void guardaEstadoYMensaje() {
        ErrorRespuesta e = new ErrorRespuesta(429, "Espera un minuto");
        assertThat(e.status()).isEqualTo(429);
        assertThat(e.mensaje()).isEqualTo("Espera un minuto");
        assertThat(e.toString()).contains("429");
    }
}
