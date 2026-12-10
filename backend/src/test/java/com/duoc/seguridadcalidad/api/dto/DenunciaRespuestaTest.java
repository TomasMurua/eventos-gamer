package com.duoc.seguridadcalidad.api.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DenunciaRespuestaTest {

    @Test
    void indicaSiElComentarioQuedoOculto() {
        assertThat(new DenunciaRespuesta(true).comentarioOculto()).isTrue();
        assertThat(new DenunciaRespuesta(false)).isEqualTo(new DenunciaRespuesta(false))
                .isNotEqualTo(new DenunciaRespuesta(true));
    }
}
