package com.duoc.seguridadcalidad.api.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class ColaModeracionTest {

    @Test
    void guardaLaVistaYLosTotales() {
        ColaModeracion cola = new ColaModeracion("PENDIENTES", 3, 1, 0, List.of());
        assertThat(cola.vista()).isEqualTo("PENDIENTES");
        assertThat(cola.pendientes()).isEqualTo(3);
        assertThat(cola.denunciados()).isEqualTo(1);
        assertThat(cola.rechazados()).isZero();
        assertThat(cola).isEqualTo(new ColaModeracion("PENDIENTES", 3, 1, 0, List.of()));
    }
}
