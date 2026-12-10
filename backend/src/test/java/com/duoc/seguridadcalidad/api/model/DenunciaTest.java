package com.duoc.seguridadcalidad.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class DenunciaTest {

    @Test
    void guardaComentarioUsuarioYMotivo() {
        Usuario ana = new Usuario("ana", "ana@correo.cl", "Ana", "hash", "USER");
        Usuario diego = new Usuario("diego", "diego@correo.cl", "Diego", "hash", "USER");
        Comentario comentario = new Comentario(null, ana, "Hola", LocalDateTime.now());
        LocalDateTime cuando = LocalDateTime.of(2026, 12, 7, 12, 0);

        Denuncia d = new Denuncia(comentario, diego, MotivoDenuncia.OFENSIVO, cuando);

        assertThat(d.getComentario()).isSameAs(comentario);
        assertThat(d.getUsuario()).isSameAs(diego);
        assertThat(d.getMotivo()).isEqualTo(MotivoDenuncia.OFENSIVO);
        assertThat(d.getCreadoEn()).isEqualTo(cuando);
        assertThat(d.getId()).isNull();
    }
}
