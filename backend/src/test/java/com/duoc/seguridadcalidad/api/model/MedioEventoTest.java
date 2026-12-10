package com.duoc.seguridadcalidad.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class MedioEventoTest {

    @Test
    void guardaLosDatosDelArchivo() {
        Usuario ana = new Usuario("ana", "ana@correo.cl", "Ana", "hash", "USER");
        LocalDateTime cuando = LocalDateTime.of(2026, 12, 7, 12, 0);
        MedioEvento m = new MedioEvento(null, ana, MedioEvento.Tipo.VIDEO, "abc.mp4", "video/mp4", 2048, "Trailer",
                cuando);
        assertThat(m.getTipo()).isEqualTo(MedioEvento.Tipo.VIDEO);
        assertThat(m.getArchivo()).isEqualTo("abc.mp4");
        assertThat(m.getContentType()).isEqualTo("video/mp4");
        assertThat(m.getTamano()).isEqualTo(2048);
        assertThat(m.getDescripcion()).isEqualTo("Trailer");
        assertThat(m.getSubidoEn()).isEqualTo(cuando);
        assertThat(m.getUsuario()).isSameAs(ana);
        assertThat(m.getEvento()).isNull();
        assertThat(m.getId()).isNull();
        assertThat(MedioEvento.Tipo.values()).containsExactly(MedioEvento.Tipo.FOTO, MedioEvento.Tipo.VIDEO);
    }
}
