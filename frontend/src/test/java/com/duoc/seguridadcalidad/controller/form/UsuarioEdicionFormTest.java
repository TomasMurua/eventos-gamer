package com.duoc.seguridadcalidad.controller.form;

import static com.duoc.seguridadcalidad.controller.form.Validacion.camposInvalidos;
import static org.assertj.core.api.Assertions.assertThat;

import com.duoc.seguridadcalidad.backend.Dtos.UsuarioAdmin;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class UsuarioEdicionFormTest {

    static final UsuarioAdmin ANA = new UsuarioAdmin(5L, "ana", "ana@eventosgamer.cl", "Ana Rojas", "USER", true,
            LocalDateTime.of(2026, 10, 1, 9, 30), 3);

    @Test
    void deCopiaLosDatosEditablesDeLaCuenta() {
        UsuarioEdicionForm form = UsuarioEdicionForm.de(ANA);

        assertThat(form.getNombre()).isEqualTo("Ana Rojas");
        assertThat(form.getEmail()).isEqualTo("ana@eventosgamer.cl");
        assertThat(form.getRol()).isEqualTo("USER");
        assertThat(form.isActivo()).isTrue();
        assertThat(form.getVersion()).isEqualTo(3);
        assertThat(camposInvalidos(form)).isEmpty();
    }

    @Test
    void paraApiEnviaLosCamposEditablesYLaVersionQueSeVio() {
        UsuarioEdicionForm form = UsuarioEdicionForm.de(ANA);
        form.setRol("ADMIN");
        form.setActivo(false);
        form.setVersion(2);

        assertThat(form.paraApi())
                .containsOnlyKeys("nombre", "email", "rol", "activo", "version")
                .containsEntry("rol", "ADMIN")
                .containsEntry("activo", false)
                .containsEntry("version", 2L);
    }

    @Test
    void rolSoloPuedeSerUsuarioOAdministrador() {
        UsuarioEdicionForm form = UsuarioEdicionForm.de(ANA);
        form.setRol("SUPERADMIN");
        assertThat(camposInvalidos(form)).containsExactly("rol");
        form.setRol("admin");
        assertThat(camposInvalidos(form)).containsExactly("rol");
    }

    @Test
    void nombreYCorreoSeValidanComoEnElRegistro() {
        UsuarioEdicionForm form = new UsuarioEdicionForm();
        form.setNombre("<img src=x>");
        form.setEmail("ana@");
        form.setRol("USER");

        assertThat(camposInvalidos(form)).containsExactlyInAnyOrder("nombre", "email");
    }
}
