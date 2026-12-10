package com.duoc.seguridadcalidad.api.dto;

import static com.duoc.seguridadcalidad.api.dto.Validacion.camposInvalidos;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ValoracionRequestTest {

    @Test
    void puntajeDe1A5() {
        assertThat(camposInvalidos(new ValoracionRequest(1))).isEmpty();
        assertThat(camposInvalidos(new ValoracionRequest(5))).isEmpty();
        assertThat(camposInvalidos(new ValoracionRequest(0))).containsExactly("puntaje");
        assertThat(camposInvalidos(new ValoracionRequest(6))).containsExactly("puntaje");
    }
}
