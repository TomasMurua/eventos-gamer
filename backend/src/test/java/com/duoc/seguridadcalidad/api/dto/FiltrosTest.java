package com.duoc.seguridadcalidad.api.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class FiltrosTest {

    @Test
    void guardaLosValoresDeCadaFiltro() {
        Filtros f = new Filtros(List.of("Tetris"), List.of("Retro"), List.of("Chile"), List.of("Talca"),
                List.of("Retro", "Torneo"));
        assertThat(f.videojuegos()).containsExactly("Tetris");
        assertThat(f.categorias()).containsExactly("Retro");
        assertThat(f.paises()).containsExactly("Chile");
        assertThat(f.ciudades()).containsExactly("Talca");
        assertThat(f.categoriasPublicables()).hasSize(2);
    }
}
