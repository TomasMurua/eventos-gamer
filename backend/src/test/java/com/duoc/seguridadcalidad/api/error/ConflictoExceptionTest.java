package com.duoc.seguridadcalidad.api.error;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ConflictoExceptionTest {

    @Test
    void guardaElMensajeParaElUsuario() {
        ConflictoException e = new ConflictoException("El correo ya está registrado");
        assertThat(e).isInstanceOf(RuntimeException.class).hasMessage("El correo ya está registrado");
        assertThat(new ErroresApi().conflicto(e).getStatusCode().value()).isEqualTo(409);
    }
}
