package com.duoc.seguridadcalidad.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class BannerTest {

    @Test
    void exponeLosDatosQueCargaJpa() {
        // Los avisos solo se cargan desde la base de datos: JPA llena los campos
        Banner b = new Banner();
        ReflectionTestUtils.setField(b, "marca", "NeonByte");
        ReflectionTestUtils.setField(b, "mensaje", "Perifericos para ganar");
        ReflectionTestUtils.setField(b, "rubro", "Perifericos");
        ReflectionTestUtils.setField(b, "activo", true);
        assertThat(b.getMarca()).isEqualTo("NeonByte");
        assertThat(b.getMensaje()).isEqualTo("Perifericos para ganar");
        assertThat(b.getRubro()).isEqualTo("Perifericos");
        assertThat(b.isActivo()).isTrue();
    }
}
