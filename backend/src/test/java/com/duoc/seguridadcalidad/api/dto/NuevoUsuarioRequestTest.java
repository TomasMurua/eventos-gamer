package com.duoc.seguridadcalidad.api.dto;

import static com.duoc.seguridadcalidad.api.dto.Validacion.camposInvalidos;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class NuevoUsuarioRequestTest {

    @Test
    void aceptaUsuarioOAdmin() {
        assertThat(camposInvalidos(new NuevoUsuarioRequest("Ana", "ana.r", "ana@correo.cl", "Torneos2026x", "USER")))
                .isEmpty();
        assertThat(camposInvalidos(new NuevoUsuarioRequest("Ana", "ana_r", "ana@correo.cl", "Torneos2026x", "ADMIN")))
                .isEmpty();
    }

    @Test
    void rechazaNombreDeUsuarioConEspaciosYRolInventado() {
        assertThat(camposInvalidos(new NuevoUsuarioRequest("A", "a b", "x", "corta", "admin")))
                .containsExactlyInAnyOrder("nombre", "username", "email", "password", "rol");
    }
}
