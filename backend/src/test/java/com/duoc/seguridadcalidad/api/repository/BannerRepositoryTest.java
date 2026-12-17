package com.duoc.seguridadcalidad.api.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.duoc.seguridadcalidad.api.ScriptsBaseDeDatos;
import com.duoc.seguridadcalidad.api.model.Banner;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;

/** Avisos activos de la portada. Cada prueba se revierte al terminar. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ScriptsBaseDeDatos.class)
@Transactional
class BannerRepositoryTest {

    @Autowired
    BannerRepository banners;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void soloDevuelveLosAvisosActivos() {
        assertThat(banners.findByActivoTrue()).extracting(Banner::getMarca)
                .containsExactlyInAnyOrder("NeonByte", "NeonByte Audio", "Fibra Ultra", "Silla Pro Arena");
        jdbc.update("update banners set activo = false where marca = 'NeonByte'");
        assertThat(banners.findByActivoTrue()).extracting(Banner::getMarca)
                .doesNotContain("NeonByte").hasSize(3).allMatch(m -> !m.isBlank());
    }
}
