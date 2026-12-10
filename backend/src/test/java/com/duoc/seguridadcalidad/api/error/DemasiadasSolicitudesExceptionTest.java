package com.duoc.seguridadcalidad.api.error;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DemasiadasSolicitudesExceptionTest {

    @Test
    void guardaElMensajeParaElUsuario() {
        DemasiadasSolicitudesException e = new DemasiadasSolicitudesException("Espera un minuto");
        assertThat(e).isInstanceOf(RuntimeException.class).hasMessage("Espera un minuto");
        assertThat(new ErroresApi().demasiadas(e).getStatusCode().value()).isEqualTo(429);
    }
}
