package com.duoc.seguridadcalidad.api.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RegistroResponseTest {

    @Test
    void devuelveSoloUsuarioYNombre() {
        RegistroResponse r = new RegistroResponse("camila", "Camila Soto");
        assertThat(r.username()).isEqualTo("camila");
        assertThat(r.nombre()).isEqualTo("Camila Soto");
        assertThat(RegistroResponse.class.getRecordComponents()).hasSize(2);
    }
}
