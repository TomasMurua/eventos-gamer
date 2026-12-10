package com.duoc.seguridadcalidad.api.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TextosTest {

    @Test
    void quitaCaracteresDeControlYEspacios() {
        assertThat(Textos.limpiar("  hola\u0000 mundo\u001b  ")).isEqualTo("hola mundo");
        // Los saltos de linea y tabulaciones se conservan
        assertThat(Textos.limpiar("linea 1\nlinea\t2")).isEqualTo("linea 1\nlinea\t2");
    }

    @Test
    void textoVacioONuloQuedaNulo() {
        assertThat(Textos.limpiar(null)).isNull();
        assertThat(Textos.limpiar("   ")).isNull();
        assertThat(Textos.limpiar("\u0007")).isNull();
    }
}
