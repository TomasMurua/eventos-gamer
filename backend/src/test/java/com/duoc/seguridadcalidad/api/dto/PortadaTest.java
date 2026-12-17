package com.duoc.seguridadcalidad.api.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class PortadaTest {

    @Test
    void agrupaLasSeccionesDeLaPaginaDeInicio() {
        BannerDto banner = new BannerDto("NeonByte", "Perifericos", "Tecnologia");
        Portada p = new Portada(List.of(), List.of(), List.of(), List.of(banner), List.of(), List.of());
        assertThat(p.banners()).containsExactly(banner);
        assertThat(p.recientes()).isEmpty();
        assertThat(p.populares()).isEmpty();
        assertThat(p.destacados()).isEmpty();
        assertThat(p.compartidos()).isEmpty();
    }
}
