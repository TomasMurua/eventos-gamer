package com.duoc.seguridadcalidad.api.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.api.model.Banner;
import org.junit.jupiter.api.Test;

class BannerDtoTest {

    @Test
    void copiaMarcaMensajeYRubro() {
        Banner b = mock(Banner.class);
        when(b.getMarca()).thenReturn("NeonByte");
        when(b.getMensaje()).thenReturn("Perifericos");
        when(b.getRubro()).thenReturn("Tecnologia");
        assertThat(BannerDto.de(b)).isEqualTo(new BannerDto("NeonByte", "Perifericos", "Tecnologia"));
    }
}
