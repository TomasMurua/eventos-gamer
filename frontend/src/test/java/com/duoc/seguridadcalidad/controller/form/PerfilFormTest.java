package com.duoc.seguridadcalidad.controller.form;

import static com.duoc.seguridadcalidad.controller.form.Validacion.camposInvalidos;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.duoc.seguridadcalidad.backend.Dtos.Usuario;
import org.junit.jupiter.api.Test;

class PerfilFormTest {

    @Test
    void seLlenaConElPerfilActualYSeEnviaSinRol() {
        PerfilForm form = PerfilForm.de(new Usuario("ana", "ana@correo.cl", "Ana Rojas", "USER", "Celeste", "nave",
                true, false));
        assertThat(form.getNombre()).isEqualTo("Ana Rojas");
        assertThat(form.getJuegosInteres()).isEqualTo("Celeste");
        assertThat(form.getAvatar()).isEqualTo("nave");
        assertThat(form.isNotifEventos()).isTrue();
        assertThat(form.isNotifComentarios()).isFalse();
        assertThat(form.avatarValido()).isTrue();
        assertThat(camposInvalidos(form)).isEmpty();
        assertThat(form.paraApi()).containsOnlyKeys("nombre", "juegosInteres", "avatar", "notifEventos",
                "notifComentarios");
    }

    @Test
    void validaNombreJuegosYAvatar() {
        PerfilForm form = new PerfilForm();
        form.setNombre("<script>");
        form.setJuegosInteres("<img src=x>");
        form.setAvatar("../../admin");
        form.setNotifEventos(true);
        form.setNotifComentarios(true);
        assertThat(camposInvalidos(form)).containsExactlyInAnyOrder("nombre", "juegosInteres");
        assertThat(form.avatarValido()).isFalse();
        assertThat(new PerfilForm().getAvatar()).isEqualTo("control");
    }

    @Test
    void laListaDeAvataresEsFijaYOrdenada() {
        assertThat(PerfilForm.AVATARES).hasSize(8).containsEntry("control", "Control").containsEntry("trofeo", "Trofeo");
        assertThat(PerfilForm.AVATARES.keySet()).startsWith("control", "corona");
        assertThatThrownBy(() -> PerfilForm.AVATARES.put("otro", "Otro")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void unaEmpresaConNumerosYSignosPuedeEditarSuPerfil() {
        PerfilForm form = PerfilForm.de(new Usuario("tech", "t@tech.cl", "Tech 2000 S.A. & Cía", "EMPRESA", null,
                "pixel", true, true));
        assertThat(camposInvalidos(form)).isEmpty();
    }
}
