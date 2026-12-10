package com.duoc.seguridadcalidad.api.dto;

import static com.duoc.seguridadcalidad.api.dto.Validacion.camposInvalidos;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ComentarioRequestTest {

    @Test
    void textoObligatorioDeHasta1000Caracteres() {
        assertThat(camposInvalidos(new ComentarioRequest("Nos vemos"))).isEmpty();
        assertThat(camposInvalidos(new ComentarioRequest("   "))).containsExactly("texto");
        assertThat(camposInvalidos(new ComentarioRequest("x".repeat(1001)))).containsExactly("texto");
    }
}
