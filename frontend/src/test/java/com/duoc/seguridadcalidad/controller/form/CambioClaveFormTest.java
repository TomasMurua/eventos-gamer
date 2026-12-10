package com.duoc.seguridadcalidad.controller.form;

import static com.duoc.seguridadcalidad.controller.form.Validacion.camposInvalidos;
import static com.duoc.seguridadcalidad.controller.form.Validacion.mensajes;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CambioClaveFormTest {

    static CambioClaveForm clave(String password, String confirmacion) {
        CambioClaveForm form = new CambioClaveForm();
        form.setPassword(password);
        form.setConfirmacion(confirmacion);
        return form;
    }

    @Test
    void contrasenaIgualASuConfirmacionCoincide() {
        CambioClaveForm form = clave("NuevaClave2026", "NuevaClave2026");

        assertThat(form.coinciden()).isTrue();
        assertThat(camposInvalidos(form)).isEmpty();
        assertThat(form.getPassword()).isEqualTo(form.getConfirmacion());
    }

    @Test
    void confirmacionDistintaOAusenteNoCoincide() {
        assertThat(clave("NuevaClave2026", "nuevaclave2026").coinciden()).isFalse();
        assertThat(clave("NuevaClave2026", null).coinciden()).isFalse();
        assertThat(clave(null, null).coinciden()).isFalse();
    }

    @Test
    void ambosCamposSonObligatorios() {
        assertThat(camposInvalidos(clave(null, " "))).containsExactlyInAnyOrder("password", "confirmacion");
        assertThat(mensajes(clave(null, null))).contains("Escribe la contraseña nueva", "Repite la contraseña");
    }

    @Test
    void largoDeLaContrasenaVaDe10A64Caracteres() {
        assertThat(camposInvalidos(clave("a".repeat(9), "x"))).containsExactly("password");
        assertThat(camposInvalidos(clave("a".repeat(10), "x"))).isEmpty();
        assertThat(camposInvalidos(clave("a".repeat(64), "x"))).isEmpty();
        assertThat(camposInvalidos(clave("a".repeat(65), "x"))).containsExactly("password");
    }
}
