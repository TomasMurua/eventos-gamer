package com.duoc.seguridadcalidad.api.dto;

import static com.duoc.seguridadcalidad.api.dto.Validacion.camposInvalidos;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RegistroEmpresaRequestTest {

    @Test
    void aceptaRazonesSocialesConNumerosYSignos() {
        assertThat(camposInvalidos(new RegistroEmpresaRequest("Pixel & Co. 2026 S.A.", "pixelco", "ventas@pixel.cl",
                "Marcas2026xy"))).isEmpty();
    }

    @Test
    void rechazaHtmlCorreoInvalidoYClaveCorta() {
        assertThat(camposInvalidos(new RegistroEmpresaRequest("<img src=x>", "p", "correo", "Corta1")))
                .containsExactlyInAnyOrder("nombre", "username", "email", "password");
        assertThat(RegistroEmpresaRequest.class.getRecordComponents()).extracting(c -> c.getName())
                .doesNotContain("rol");
    }
}
