package com.duoc.seguridadcalidad.api.dto;

import static com.duoc.seguridadcalidad.api.dto.Validacion.camposInvalidos;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ActualizarUsuarioRequestTest {

    @Test
    void aceptaDatosValidos() {
        ActualizarUsuarioRequest r = new ActualizarUsuarioRequest("Ana María O'Neil", "ana@correo.cl", "ADMIN", false, 3L);
        assertThat(camposInvalidos(r)).isEmpty();
        assertThat(r.activo()).isFalse();
    }

    @Test
    void rechazaRolDesconocidoNombreConHtmlEstadoYVersionFaltantes() {
        assertThat(camposInvalidos(new ActualizarUsuarioRequest("<b>Ana</b>", "no-es-correo", "ROOT", null, null)))
                .containsExactlyInAnyOrder("nombre", "email", "rol", "activo", "version");
    }
}
