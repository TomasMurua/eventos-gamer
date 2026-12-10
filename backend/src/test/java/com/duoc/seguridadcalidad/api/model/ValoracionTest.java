package com.duoc.seguridadcalidad.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class ValoracionTest {

    @Test
    void cambiarReemplazaElPuntaje() {
        Usuario ana = new Usuario("ana", "ana@correo.cl", "Ana", "hash", "USER");
        Valoracion v = new Valoracion(null, ana, 2, LocalDateTime.now().minusDays(1));
        assertThat(v.getPuntaje()).isEqualTo(2);
        assertThat(v.getUsuario()).isSameAs(ana);
        v.cambiar(5, LocalDateTime.now());
        assertThat(v.getPuntaje()).isEqualTo(5);
    }
}
