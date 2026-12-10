package com.duoc.seguridadcalidad.api.dto;

import static com.duoc.seguridadcalidad.api.dto.Validacion.camposInvalidos;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RegistroRequestTest {

    @Test
    void aceptaUnRegistroValido() {
        assertThat(camposInvalidos(new RegistroRequest("Camila Soto", "camila", "camila@correo.cl", "Torneos2026x")))
                .isEmpty();
    }

    @Test
    void rechazaHtmlCorreoInvalidoYClaveCorta() {
        assertThat(camposInvalidos(new RegistroRequest("<script>", "ca", "no-es-correo", "Corta1")))
                .containsExactlyInAnyOrder("nombre", "username", "email", "password");
        // No trae un campo de rol: nadie se registra como ADMIN
        assertThat(RegistroRequest.class.getRecordComponents()).extracting(c -> c.getName()).doesNotContain("rol");
    }
}
