package com.duoc.seguridadcalidad.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class EstadoComentarioTest {

    @Test
    void tieneLosTresEstadosQuePermiteLaBaseDeDatos() {
        // Deben coincidir con la restriccion CHECK de evento_comentarios
        assertThat(EstadoComentario.values()).extracting(Enum::name)
                .containsExactly("PUBLICADO", "PENDIENTE", "RECHAZADO");
        assertThat(EstadoComentario.valueOf("PENDIENTE")).isEqualTo(EstadoComentario.PENDIENTE);
    }
}
