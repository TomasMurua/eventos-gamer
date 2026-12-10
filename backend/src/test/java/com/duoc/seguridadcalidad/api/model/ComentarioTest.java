package com.duoc.seguridadcalidad.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class ComentarioTest {

    final Usuario ana = usuario(1, "ana");
    final Usuario admin = usuario(2, "admin");
    final LocalDateTime ahora = LocalDateTime.of(2026, 12, 7, 12, 0);

    static Usuario usuario(long id, String username) {
        Usuario u = new Usuario(username, username + "@correo.cl", username, "hash", "USER");
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    @Test
    void nuevoComentarioQuedaPublicado() {
        Comentario c = new Comentario(null, ana, "Hola", ahora);
        assertThat(c.getEstado()).isEqualTo(EstadoComentario.PUBLICADO);
        assertThat(c.getTexto()).isEqualTo("Hola");
        assertThat(c.getCreadoEn()).isEqualTo(ahora);
        assertThat(c.getUsuario()).isSameAs(ana);
        assertThat(c.getEvento()).isNull();
        assertThat(c.getId()).isNull();
        assertThat(c.getMotivoRevision()).isNull();
    }

    @Test
    void retenerRecortaElMotivoAlLargoDeLaColumna() {
        Comentario c = new Comentario(null, ana, "Hola", ahora);
        c.retener("m".repeat(200));
        assertThat(c.getEstado()).isEqualTo(EstadoComentario.PENDIENTE);
        assertThat(c.getMotivoRevision()).hasSize(Comentario.LARGO_MOTIVO);
        c.retener("corto");
        assertThat(c.getMotivoRevision()).isEqualTo("corto");
    }

    @Test
    void aprobarYRechazarAnotanAlModerador() {
        Comentario c = new Comentario(null, ana, "Hola", ahora);
        c.rechazar(admin, ahora);
        assertThat(c.getEstado()).isEqualTo(EstadoComentario.RECHAZADO);
        assertThat(c.getModeradoPor()).isSameAs(admin);
        c.aprobar(admin, ahora.plusMinutes(1));
        assertThat(c.getEstado()).isEqualTo(EstadoComentario.PUBLICADO);
        assertThat(c.getModeradoEn()).isEqualTo(ahora.plusMinutes(1));
    }

    @Test
    void esDeComparaPorId() {
        Comentario c = new Comentario(null, ana, "Hola", ahora);
        assertThat(c.esDe(usuario(1, "ana-recargada"))).isTrue();
        assertThat(c.esDe(admin)).isFalse();
        assertThat(c.esDe(null)).isFalse();
    }
}
