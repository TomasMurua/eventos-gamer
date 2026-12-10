package com.duoc.seguridadcalidad.api.dto;

import static com.duoc.seguridadcalidad.api.dto.Validacion.camposInvalidos;
import static org.assertj.core.api.Assertions.assertThat;

import com.duoc.seguridadcalidad.api.model.MotivoDenuncia;
import org.junit.jupiter.api.Test;

class DenunciaRequestTest {

    @Test
    void exigeUnMotivoDeLaLista() {
        assertThat(camposInvalidos(new DenunciaRequest(MotivoDenuncia.OFENSIVO))).isEmpty();
        assertThat(camposInvalidos(new DenunciaRequest(null))).containsExactly("motivo");
    }
}
