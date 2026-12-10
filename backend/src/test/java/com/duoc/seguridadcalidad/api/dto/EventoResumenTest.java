package com.duoc.seguridadcalidad.api.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.api.model.Evento;
import com.duoc.seguridadcalidad.api.model.FotoEvento;
import com.duoc.seguridadcalidad.api.model.Modalidad;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class EventoResumenTest {

    static Evento evento() {
        return new Evento("Feria Retro", "Tetris", "Retro", Modalidad.PRESENCIAL, "Chile", "Talca",
                LocalDateTime.of(2027, 1, 10, 11, 0), "Gimnasio", null, "Club", "Resumen corto", "Descripcion",
                "Requisitos", "Inscripcion", 50, null, LocalDateTime.now());
    }

    @Test
    void sinFotosNoTienePortada() {
        EventoResumen r = EventoResumen.de(evento());
        assertThat(r.nombre()).isEqualTo("Feria Retro");
        assertThat(r.resumen()).isEqualTo("Resumen corto");
        assertThat(r.modalidad()).isEqualTo(Modalidad.PRESENCIAL);
        assertThat(r.portada()).isNull();
        assertThat(r.destacado()).isFalse();
    }

    @Test
    void laPrimeraFotoEsLaPortada() {
        Evento e = evento();
        FotoEvento primera = mock(FotoEvento.class);
        when(primera.getUrl()).thenReturn("/img/a.svg");
        e.getFotos().add(primera);
        e.getFotos().add(mock(FotoEvento.class));
        assertThat(EventoResumen.de(e).portada()).isEqualTo("/img/a.svg");
    }
}
