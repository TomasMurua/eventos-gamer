package com.duoc.seguridadcalidad.api.dto;

import static com.duoc.seguridadcalidad.api.dto.Validacion.camposInvalidos;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CambioClaveRequestTest {

    @Test
    void exigeEntre10Y64Caracteres() {
        assertThat(camposInvalidos(new CambioClaveRequest("Torneos2026x"))).isEmpty();
        assertThat(camposInvalidos(new CambioClaveRequest("Corta1"))).containsExactly("password");
        assertThat(camposInvalidos(new CambioClaveRequest("A1" + "x".repeat(63)))).containsExactly("password");
        assertThat(camposInvalidos(new CambioClaveRequest(null))).containsExactly("password");
    }
}
