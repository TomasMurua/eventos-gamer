package com.duoc.seguridadcalidad.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class UsuarioTest {

    @Test
    void cuentaNuevaQuedaActivaYSinCambioDeClave() {
        Usuario u = new Usuario("ana", "ana@correo.cl", "Ana Rojas", "hash", "USER");
        assertThat(u.isActivo()).isTrue();
        assertThat(u.esAdmin()).isFalse();
        assertThat(u.getClaveCambiadaEn()).isNull();
        assertThat(u.getCreadoEn()).isNotNull();
        assertThat(u.getJuegosInteres()).isNull();
        assertThat(u.getId()).isNull();
    }

    @Test
    void settersDelPanelDeAdministracion() {
        Usuario u = new Usuario("ana", "ana@correo.cl", "Ana", "hash", "USER");
        u.setNombre("Ana Maria");
        u.setEmail("anam@correo.cl");
        u.setRol("ADMIN");
        u.setActivo(false);
        u.setPasswordHash("otro");
        assertThat(u.getNombre()).isEqualTo("Ana Maria");
        assertThat(u.getEmail()).isEqualTo("anam@correo.cl");
        assertThat(u.esAdmin()).isTrue();
        assertThat(u.isActivo()).isFalse();
        assertThat(u.getPasswordHash()).isEqualTo("otro");
        assertThat(u.getUsername()).isEqualTo("ana");
        assertThat(u.getRol()).isEqualTo("ADMIN");
    }

    @Test
    void cambiarClaveGuardaLaHoraRedondeadaAlSegundoSiguiente() {
        Usuario u = new Usuario("ana", "ana@correo.cl", "Ana", "hash", "USER");
        u.cambiarClave("nuevo", LocalDateTime.of(2026, 12, 7, 10, 0, 0, 100_000_000));
        assertThat(u.getPasswordHash()).isEqualTo("nuevo");
        assertThat(u.getClaveCambiadaEn()).isEqualTo(LocalDateTime.of(2026, 12, 7, 10, 0, 1));
    }

    @Test
    void perfilConAvatarYAvisos() {
        Usuario u = new Usuario("ana", "ana@correo.cl", "Ana", "hash", "USER");
        assertThat(u.getAvatar()).isEqualTo(Avatares.POR_DEFECTO);
        assertThat(u.isNotifEventos()).isTrue();
        assertThat(u.isNotifComentarios()).isTrue();
        assertThat(u.esEmpresa()).isFalse();

        u.actualizarPerfil("Ana María", "Celeste", "corona", false, true);

        assertThat(u.getNombre()).isEqualTo("Ana María");
        assertThat(u.getJuegosInteres()).isEqualTo("Celeste");
        assertThat(u.getAvatar()).isEqualTo("corona");
        assertThat(u.isNotifEventos()).isFalse();
        assertThat(u.isNotifComentarios()).isTrue();
        assertThat(new Usuario("neon", "n@correo.cl", "Neon", "hash", "EMPRESA").esEmpresa()).isTrue();
    }
}
