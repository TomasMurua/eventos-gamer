package com.duoc.seguridadcalidad.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MotivoDenunciaTest {

    @Test
    void cadaMotivoTieneUnaDescripcion() {
        assertThat(MotivoDenuncia.values()).extracting(Enum::name).containsExactly("OFENSIVO", "ILEGAL", "SPAM", "OTRO");
        assertThat(MotivoDenuncia.SPAM.getDescripcion()).isEqualTo("Spam o publicidad");
        assertThat(MotivoDenuncia.values()).allSatisfy(m -> assertThat(m.getDescripcion()).isNotBlank());
    }
}
