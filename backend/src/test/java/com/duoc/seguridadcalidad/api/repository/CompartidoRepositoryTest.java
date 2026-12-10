package com.duoc.seguridadcalidad.api.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.duoc.seguridadcalidad.api.ScriptsBaseDeDatos;
import com.duoc.seguridadcalidad.api.model.Compartido;
import com.duoc.seguridadcalidad.api.model.Usuario;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;

/** Muro de la comunidad. Cada prueba se revierte al terminar. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ScriptsBaseDeDatos.class)
@Transactional
class CompartidoRepositoryTest {

    @Autowired
    CompartidoRepository compartidos;

    @Autowired
    EventoRepository eventos;

    @Autowired
    UsuarioRepository usuarios;

    @Test
    void elMuroMuestraPrimeroLoMasReciente() {
        Usuario diego = usuarios.findByUsername("diego").orElseThrow();
        long antes = compartidos.countByEventoId(7L);
        compartidos.saveAndFlush(new Compartido(eventos.findById(7L).orElseThrow(), diego, "Al futuro",
                LocalDateTime.now().plusYears(1)));

        assertThat(compartidos.recientes(PageRequest.of(0, 6))).first()
                .extracting(Compartido::getMensaje).isEqualTo("Al futuro");
        assertThat(compartidos.recientes(PageRequest.of(0, 1))).hasSize(1);
        assertThat(compartidos.countByEventoId(7L)).isEqualTo(antes + 1);
        assertThat(compartidos.existsByEventoIdAndUsuarioId(7L, diego.getId())).isTrue();
        assertThat(compartidos.existsByEventoIdAndUsuarioId(7L, 987654L)).isFalse();
    }
}
