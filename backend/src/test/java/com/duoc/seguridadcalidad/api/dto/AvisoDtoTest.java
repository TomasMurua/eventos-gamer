package com.duoc.seguridadcalidad.api.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class AvisoDtoTest {

    @Test
    void guardaElTipoElTextoYElEvento() {
        LocalDateTime fecha = LocalDateTime.of(2026, 12, 27, 12, 0);
        AvisoDto a = new AvisoDto("EVENTO", "Próximo evento de Celeste", 9L, "Speedrun Maratón Solidaria", fecha);
        assertThat(a.tipo()).isEqualTo("EVENTO");
        assertThat(a.eventoId()).isEqualTo(9L);
        assertThat(a.evento()).isEqualTo("Speedrun Maratón Solidaria");
        assertThat(a.fecha()).isEqualTo(fecha);
        assertThat(a.texto()).contains("Celeste");
    }
}
