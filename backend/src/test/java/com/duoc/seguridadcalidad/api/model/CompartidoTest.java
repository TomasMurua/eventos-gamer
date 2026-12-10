package com.duoc.seguridadcalidad.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class CompartidoTest {

    @Test
    void guardaEventoUsuarioYMensaje() {
        Usuario ana = new Usuario("ana", "ana@correo.cl", "Ana", "hash", "USER");
        LocalDateTime cuando = LocalDateTime.of(2026, 11, 2, 10, 0);
        Compartido c = new Compartido(null, ana, "Vamos", cuando);
        assertThat(c.getUsuario()).isSameAs(ana);
        assertThat(c.getMensaje()).isEqualTo("Vamos");
        assertThat(c.getCreadoEn()).isEqualTo(cuando);
        assertThat(c.getEvento()).isNull();
    }
}
