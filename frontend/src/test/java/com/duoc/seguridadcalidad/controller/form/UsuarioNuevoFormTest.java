package com.duoc.seguridadcalidad.controller.form;

import static com.duoc.seguridadcalidad.controller.form.Validacion.camposInvalidos;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class UsuarioNuevoFormTest {

    static UsuarioNuevoForm cuenta(String rol) {
        UsuarioNuevoForm form = new UsuarioNuevoForm();
        form.setNombre("Camila Soto");
        form.setUsername("camila");
        form.setEmail("camila@correo.cl");
        form.setPassword("Torneos2026x");
        form.setConfirmacion("Torneos2026x");
        form.setRol(rol);
        return form;
    }

    @Test
    void cuentaNuevaParteConRolUsuario() {
        assertThat(new UsuarioNuevoForm().getRol()).isEqualTo("USER");
    }

    @Test
    void paraApiAgregaElRolALosDatosDelRegistro() {
        assertThat(cuenta("ADMIN").paraApi())
                .containsOnlyKeys("nombre", "username", "email", "password", "rol")
                .containsEntry("rol", "ADMIN")
                .containsEntry("username", "camila");
    }

    @Test
    void rolDebeSerUsuarioOAdministrador() {
        assertThat(camposInvalidos(cuenta("ADMIN"))).isEmpty();
        assertThat(camposInvalidos(cuenta("ROOT"))).containsExactly("rol");
        assertThat(camposInvalidos(cuenta(""))).containsExactly("rol");
    }

    @Test
    void heredaLasReglasDelRegistro() {
        UsuarioNuevoForm form = cuenta("USER");
        form.setUsername("con espacio");
        form.setPassword("corta");

        assertThat(camposInvalidos(form)).containsExactlyInAnyOrder("username", "password");
    }
}
