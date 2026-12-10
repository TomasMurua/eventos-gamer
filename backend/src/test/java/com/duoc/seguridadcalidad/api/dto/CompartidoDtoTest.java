package com.duoc.seguridadcalidad.api.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.api.model.Compartido;
import com.duoc.seguridadcalidad.api.model.Evento;
import com.duoc.seguridadcalidad.api.model.Usuario;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class CompartidoDtoTest {

    @Test
    void muestraElEventoYQuienLoCompartio() {
        Evento evento = mock(Evento.class);
        when(evento.getId()).thenReturn(2L);
        when(evento.getNombre()).thenReturn("Copa de pelea");
        Usuario ana = new Usuario("ana", "ana@correo.cl", "Ana", "hash", "USER");
        LocalDateTime fecha = LocalDateTime.of(2026, 11, 2, 10, 0);

        CompartidoDto dto = CompartidoDto.de(new Compartido(evento, ana, "Vamos", fecha));

        assertThat(dto).isEqualTo(new CompartidoDto(2L, "Copa de pelea", "ana", "Vamos", fecha));
    }
}
