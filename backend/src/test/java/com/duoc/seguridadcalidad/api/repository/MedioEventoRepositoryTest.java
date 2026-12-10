package com.duoc.seguridadcalidad.api.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.duoc.seguridadcalidad.api.ScriptsBaseDeDatos;
import com.duoc.seguridadcalidad.api.model.Evento;
import com.duoc.seguridadcalidad.api.model.MedioEvento;
import com.duoc.seguridadcalidad.api.model.Usuario;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

/** Fotos y videos de los eventos y cuota por usuario. Cada prueba se revierte al terminar. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ScriptsBaseDeDatos.class)
@Transactional
class MedioEventoRepositoryTest {

    @Autowired
    MedioEventoRepository medios;

    @Autowired
    EventoRepository eventos;

    @Autowired
    UsuarioRepository usuarios;

    @Test
    void listaCuentaYSumaLosBytesDeCadaUsuario() {
        Usuario nuevo = usuarios.saveAndFlush(new Usuario("medios-repo", "medios-repo@pruebas.cl", "Medios", "hash",
                "USER"));
        Evento evento = eventos.findById(9L).orElseThrow();
        assertThat(medios.bytesSubidosPor(nuevo.getId())).isZero();
        long antes = medios.countByEventoId(9L);
        LocalDateTime base = LocalDateTime.of(2026, 12, 1, 10, 0);
        MedioEvento segundo = medios.save(new MedioEvento(evento, nuevo, MedioEvento.Tipo.VIDEO,
                "00000000-0000-0000-0000-000000000002.mp4", "video/mp4", 300, "Video", base.plusMinutes(1)));
        MedioEvento primero = medios.save(new MedioEvento(evento, nuevo, MedioEvento.Tipo.FOTO,
                "00000000-0000-0000-0000-000000000001.png", "image/png", 200, "Foto", base));
        medios.flush();

        assertThat(medios.bytesSubidosPor(nuevo.getId())).isEqualTo(500);
        assertThat(medios.countByEventoId(9L)).isEqualTo(antes + 2);
        assertThat(medios.findByEventoIdOrderBySubidoEnAsc(9L)).extracting(MedioEvento::getId)
                .containsSubsequence(primero.getId(), segundo.getId());
        assertThat(medios.findByIdAndEventoId(primero.getId(), 9L)).isPresent();
        // Un medio no se puede pedir a traves de otro evento
        assertThat(medios.findByIdAndEventoId(primero.getId(), 1L)).isEmpty();
    }
}
