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

    @Test
    void lasMarcasDeUnaEmpresaDesactivadaDejanDeSalir() {
        assertThat(banners.publicablesEnInicio()).extracting(Banner::getMarca)
                .containsExactly("NeonByte", "Fibra Ultra", "Silla Pro Arena");
        assertThat(banners.publicablesEnBusqueda()).extracting(Banner::getMarca)
                .containsExactly("NeonByte", "NeonByte Audio", "Silla Pro Arena");
        assertThat(banners.publicablesEnEventos()).extracting(Banner::getMarca)
                .containsExactly("NeonByte", "NeonByte Audio", "Fibra Ultra");
        assertThat(banners.presentesEn(6L)).extracting(Banner::getMarca).containsExactly("NeonByte", "NeonByte Audio");

        // Un administrador desactiva la cuenta de la empresa: sus avisos salen de todas las secciones
        jdbc.update("update usuarios set activo = false where username = 'neonbyte'");
        assertThat(banners.publicablesEnBusqueda()).extracting(Banner::getMarca).containsExactly("Silla Pro Arena");
        assertThat(banners.presentesEn(6L)).isEmpty();

        // Lo mismo si le cambia el rol a USER
        jdbc.update("update usuarios set activo = true, rol = 'USER' where username = 'neonbyte'");
        assertThat(banners.publicablesEnEventos()).extracting(Banner::getMarca).containsExactly("Fibra Ultra");
    }
}
