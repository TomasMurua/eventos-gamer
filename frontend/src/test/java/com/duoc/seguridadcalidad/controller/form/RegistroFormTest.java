package com.duoc.seguridadcalidad.controller.form;

import static com.duoc.seguridadcalidad.controller.form.Validacion.camposInvalidos;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RegistroFormTest {

    static RegistroForm registro(String nombre, String username, String email, String password) {
        RegistroForm form = new RegistroForm();
        form.setNombre(nombre);
        form.setUsername(username);
        form.setEmail(email);
        form.setPassword(password);
        form.setConfirmacion(password);
        return form;
    }

    @Test
    void registroValidoNoTieneErrores() {
        RegistroForm form = registro("Camila Soto-O'Brien", "camila.soto_1", "camila@correo.cl", "Torneos2026x");

        assertThat(camposInvalidos(form)).isEmpty();
        assertThat(form.getNombre()).isEqualTo("Camila Soto-O'Brien");
        assertThat(form.getUsername()).isEqualTo("camila.soto_1");
        assertThat(form.getEmail()).isEqualTo("camila@correo.cl");
        assertThat(form.getConfirmacion()).isEqualTo("Torneos2026x");
    }

    @Test
    void paraApiNoEnviaLaConfirmacionNiUnRol() {
        RegistroForm form = registro("Camila Soto", "camila", "camila@correo.cl", "Torneos2026x");

        assertThat(form.paraApi()).containsExactly(
                Map.entry("nombre", "Camila Soto"),
                Map.entry("username", "camila"),
                Map.entry("email", "camila@correo.cl"),
                Map.entry("password", "Torneos2026x"));
    }

    /** El formulario no deja fuera a nadie por su nombre: tildes, ñ, apellidos mapuche, guiones y otros alfabetos. */
    @ParameterizedTest
    @ValueSource(strings = {"José Ñancupil", "Lautaro Huenchumilla", "María-Jesús O'Ryan", "Nguyễn Văn An",
            "Zoë Ångström", "Ana"})
    void nombresDeCualquierOrigenSonValidos(String nombre) {
        assertThat(camposInvalidos(registro(nombre, "jugador_1", "jugador@correo.cl", "Torneos2026x"))).isEmpty();
    }

    @Test
    void rechazaHtmlUsuarioConEspaciosCorreoInvalidoYClaveCorta() {
        RegistroForm form = registro("<script>", "ana rojas", "no-es-correo", "Corta1");

        assertThat(camposInvalidos(form)).containsExactlyInAnyOrder("nombre", "username", "email", "password");
    }

    @Test
    void camposVaciosSonObligatorios() {
        assertThat(camposInvalidos(new RegistroForm()))
                .containsExactlyInAnyOrder("nombre", "username", "email", "password", "confirmacion");
    }

    @Test
    void respetaLosLargosMaximos() {
        String correo121 = "a".repeat(60) + "@" + "b".repeat(57) + ".cl";
        RegistroForm form = registro("a".repeat(81), "a".repeat(41), correo121, "a".repeat(65));

        assertThat(camposInvalidos(form)).containsExactlyInAnyOrder("nombre", "username", "email", "password");
    }
}
