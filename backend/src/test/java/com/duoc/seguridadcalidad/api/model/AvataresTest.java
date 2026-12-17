package com.duoc.seguridadcalidad.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AvataresTest {

    @Test
    void soloAceptaLosAvataresDeLaLista() {
        assertThat(Avatares.DISPONIBLES).hasSize(8).contains(Avatares.POR_DEFECTO);
        assertThat(Avatares.valido("corona")).isTrue();
        assertThat(Avatares.valido("../../etc/passwd")).isFalse();
        assertThat(Avatares.valido("https://otro.sitio/a.png")).isFalse();
        assertThat(Avatares.valido(null)).isFalse();
    }

    @Test
    void lasSeccionesDelSitioSonTres() {
        assertThat(SeccionSitio.values()).containsExactly(SeccionSitio.INICIO, SeccionSitio.BUSQUEDA,
                SeccionSitio.EVENTOS);
        assertThat(SeccionSitio.valueOf("BUSQUEDA")).isEqualTo(SeccionSitio.BUSQUEDA);
    }
}
