package com.duoc.seguridadcalidad.api.dto;

import static com.duoc.seguridadcalidad.api.dto.Validacion.camposInvalidos;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CompartirRequestTest {

    @Test
    void mensajeOpcionalDeHasta280Caracteres() {
        assertThat(camposInvalidos(new CompartirRequest(null))).isEmpty();
        assertThat(camposInvalidos(new CompartirRequest("x".repeat(280)))).isEmpty();
        assertThat(camposInvalidos(new CompartirRequest("x".repeat(281)))).containsExactly("mensaje");
    }
}
