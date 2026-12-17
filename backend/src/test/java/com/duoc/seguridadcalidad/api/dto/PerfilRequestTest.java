package com.duoc.seguridadcalidad.api.dto;

import static com.duoc.seguridadcalidad.api.dto.Validacion.camposInvalidos;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PerfilRequestTest {

    @Test
    void aceptaUnPerfilValidoConJuegosVacios() {
        assertThat(camposInvalidos(new PerfilRequest("Ana Rojas", "Street Fighter 6, Celeste", "corona", true, false)))
                .isEmpty();
        assertThat(camposInvalidos(new PerfilRequest("Ana Rojas", null, "control", false, false))).isEmpty();
    }

    @Test
    void rechazaHtmlEnElNombreYEnLosJuegos() {
        assertThat(camposInvalidos(new PerfilRequest("<b>Ana</b>", "<script>alert(1)</script>", "", true, true)))
                .containsExactlyInAnyOrder("nombre", "juegosInteres", "avatar");
    }

    @Test
    void noTraeRolUsuarioNiCorreo() {
        // Un campo extra en el JSON no sirve para cambiar el rol ni la cuenta
        assertThat(PerfilRequest.class.getRecordComponents()).extracting(c -> c.getName())
                .doesNotContain("rol", "username", "email", "password");
    }
}
