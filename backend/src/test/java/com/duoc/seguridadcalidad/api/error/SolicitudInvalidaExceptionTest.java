package com.duoc.seguridadcalidad.api.error;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SolicitudInvalidaExceptionTest {

    @Test
    void guardaElMensajeParaElUsuario() {
        SolicitudInvalidaException e = new SolicitudInvalidaException("La categoría no es válida");
        assertThat(e).isInstanceOf(RuntimeException.class).hasMessage("La categoría no es válida");
        assertThat(new ErroresApi().reglaDeNegocio(e).getBody().mensaje()).isEqualTo("La categoría no es válida");
    }
}
