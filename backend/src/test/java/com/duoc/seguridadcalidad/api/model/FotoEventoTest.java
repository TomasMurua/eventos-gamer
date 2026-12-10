package com.duoc.seguridadcalidad.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class FotoEventoTest {

    @Test
    void exponeLosDatosQueCargaJpa() {
        FotoEvento f = new FotoEvento();
        ReflectionTestUtils.setField(f, "url", "/img/eventos/evento-1-a.svg");
        ReflectionTestUtils.setField(f, "descripcion", "Pabellon principal");
        ReflectionTestUtils.setField(f, "orden", 1);
        assertThat(f.getUrl()).isEqualTo("/img/eventos/evento-1-a.svg");
        assertThat(f.getDescripcion()).isEqualTo("Pabellon principal");
        assertThat(f.getOrden()).isEqualTo(1);
    }
}
