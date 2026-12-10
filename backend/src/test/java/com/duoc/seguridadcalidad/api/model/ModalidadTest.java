package com.duoc.seguridadcalidad.api.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ModalidadTest {

    @Test
    void soloPresencialUOnline() {
        assertThat(Modalidad.values()).containsExactly(Modalidad.PRESENCIAL, Modalidad.ONLINE);
        assertThat(Modalidad.valueOf("ONLINE")).isEqualTo(Modalidad.ONLINE);
        assertThatThrownBy(() -> Modalidad.valueOf("HIBRIDO")).isInstanceOf(IllegalArgumentException.class);
    }
}
