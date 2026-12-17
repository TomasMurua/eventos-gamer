package com.duoc.seguridadcalidad.api.dto;

import static com.duoc.seguridadcalidad.api.dto.Validacion.camposInvalidos;
import static org.assertj.core.api.Assertions.assertThat;

import com.duoc.seguridadcalidad.api.model.Modalidad;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class NuevoEventoRequestTest {

    static NuevoEventoRequest evento(LocalDateTime fecha, Integer cupos) {
        return new NuevoEventoRequest("Torneo", "Tekken 8", "Torneo", Modalidad.PRESENCIAL, "Chile", "Talca", fecha,
                "Gimnasio", null, "Club", "Resumen", "Descripcion", "Requisitos", "Inscripcion", cupos,
                null, null, null, null, null);
    }

    @Test
    void aceptaUnEventoFuturo() {
        assertThat(camposInvalidos(evento(LocalDateTime.now().plusDays(1), 10))).isEmpty();
        assertThat(camposInvalidos(evento(LocalDateTime.now().plusDays(1), null))).isEmpty();
    }

    @Test
    void rechazaFechasPasadasYCuposFueraDeRango() {
        assertThat(camposInvalidos(evento(LocalDateTime.now().minusDays(1), 0)))
                .containsExactlyInAnyOrder("fechaHora", "cupos");
        assertThat(camposInvalidos(evento(null, 100_001))).containsExactlyInAnyOrder("fechaHora", "cupos");
    }
}
