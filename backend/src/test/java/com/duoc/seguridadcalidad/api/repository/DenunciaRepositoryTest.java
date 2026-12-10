package com.duoc.seguridadcalidad.api.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.duoc.seguridadcalidad.api.ScriptsBaseDeDatos;
import com.duoc.seguridadcalidad.api.model.Comentario;
import com.duoc.seguridadcalidad.api.model.Denuncia;
import com.duoc.seguridadcalidad.api.model.MotivoDenuncia;
import com.duoc.seguridadcalidad.api.model.Usuario;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

/** Denuncias por comentario. Cada prueba se revierte al terminar. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ScriptsBaseDeDatos.class)
@Transactional
class DenunciaRepositoryTest {

    @Autowired
    DenunciaRepository denuncias;

    @Autowired
    ComentarioRepository comentarios;

    @Autowired
    EventoRepository eventos;

    @Autowired
    UsuarioRepository usuarios;

    @Test
    void cuentaBuscaYBorraLasDenunciasDeUnComentario() {
        Usuario ana = usuarios.findByUsername("ana").orElseThrow();
        Usuario diego = usuarios.findByUsername("diego").orElseThrow();
        Usuario admin = usuarios.findByUsername("admin").orElseThrow();
        Comentario uno = comentarios.save(new Comentario(eventos.findById(9L).orElseThrow(), ana, "Uno",
                LocalDateTime.now()));
        Comentario dos = comentarios.save(new Comentario(eventos.findById(9L).orElseThrow(), ana, "Dos",
                LocalDateTime.now()));
        denuncias.save(new Denuncia(uno, diego, MotivoDenuncia.SPAM, LocalDateTime.now()));
        denuncias.save(new Denuncia(uno, admin, MotivoDenuncia.OFENSIVO, LocalDateTime.now()));
        denuncias.save(new Denuncia(dos, diego, MotivoDenuncia.OTRO, LocalDateTime.now()));
        denuncias.flush();

        assertThat(denuncias.existsByComentarioIdAndUsuarioId(uno.getId(), diego.getId())).isTrue();
        assertThat(denuncias.existsByComentarioIdAndUsuarioId(uno.getId(), ana.getId())).isFalse();
        assertThat(denuncias.countByComentarioId(uno.getId())).isEqualTo(2);
        assertThat(denuncias.deComentarios(List.of(uno.getId(), dos.getId()))).hasSize(3);

        assertThat(denuncias.borrarDeComentario(uno.getId())).isEqualTo(2);
        assertThat(denuncias.countByComentarioId(uno.getId())).isZero();
        assertThat(denuncias.countByComentarioId(dos.getId())).isEqualTo(1);
    }
}
