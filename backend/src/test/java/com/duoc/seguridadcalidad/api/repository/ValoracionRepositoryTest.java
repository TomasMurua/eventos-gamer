package com.duoc.seguridadcalidad.api.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.duoc.seguridadcalidad.api.ScriptsBaseDeDatos;
import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.model.Valoracion;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

/** Valoraciones por evento y por usuario. Cada prueba se revierte al terminar. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ScriptsBaseDeDatos.class)
@Transactional
class ValoracionRepositoryTest {

    @Autowired
    ValoracionRepository valoraciones;

    @Autowired
    EventoRepository eventos;

    @Autowired
    UsuarioRepository usuarios;

    @Test
    void buscaLasValoracionesDelEventoYLaDelUsuario() {
        Usuario admin = usuarios.findByUsername("admin").orElseThrow();
        Usuario ana = usuarios.findByUsername("ana").orElseThrow();
        int antes = valoraciones.findByEventoId(7L).size();
        valoraciones.saveAndFlush(new Valoracion(eventos.findById(7L).orElseThrow(), admin, 3, LocalDateTime.now()));

        assertThat(valoraciones.findByEventoId(7L)).hasSize(antes + 1);
        assertThat(valoraciones.findByEventoIdAndUsuarioId(7L, admin.getId())).get()
                .extracting(Valoracion::getPuntaje).isEqualTo(3);
        // Datos iniciales: ana valoro el evento 1 con 5
        assertThat(valoraciones.findByEventoIdAndUsuarioId(1L, ana.getId())).get()
                .extracting(Valoracion::getPuntaje).isEqualTo(5);
        assertThat(valoraciones.findByEventoIdAndUsuarioId(7L, 987654L)).isEmpty();
    }
}
