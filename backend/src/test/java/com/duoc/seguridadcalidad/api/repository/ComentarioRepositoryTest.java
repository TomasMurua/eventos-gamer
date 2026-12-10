package com.duoc.seguridadcalidad.api.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.duoc.seguridadcalidad.api.ScriptsBaseDeDatos;
import com.duoc.seguridadcalidad.api.model.Comentario;
import com.duoc.seguridadcalidad.api.model.Denuncia;
import com.duoc.seguridadcalidad.api.model.EstadoComentario;
import com.duoc.seguridadcalidad.api.model.Evento;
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
import org.springframework.data.domain.PageRequest;

/** Comentarios visibles y cola de moderacion. Cada prueba se revierte al terminar. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ScriptsBaseDeDatos.class)
@Transactional
class ComentarioRepositoryTest {

    @Autowired
    ComentarioRepository comentarios;

    @Autowired
    DenunciaRepository denuncias;

    @Autowired
    EventoRepository eventos;

    @Autowired
    UsuarioRepository usuarios;

    Usuario ana;
    Usuario diego;
    Evento evento;

    Comentario comentar(Usuario autor, String texto, LocalDateTime cuando) {
        return comentarios.save(new Comentario(evento, autor, texto, cuando));
    }

    void preparar() {
        ana = usuarios.findByUsername("ana").orElseThrow();
        diego = usuarios.findByUsername("diego").orElseThrow();
        evento = eventos.findById(10L).orElseThrow();
    }

    @Test
    void cadaUsuarioVeLosPublicadosYSusPropiosPendientes() {
        preparar();
        LocalDateTime base = LocalDateTime.of(2026, 12, 1, 10, 0);
        Comentario publicado = comentar(ana, "Publicado", base);
        Comentario pendiente = comentar(ana, "Pendiente", base.plusMinutes(1));
        pendiente.retener("filtro");
        Comentario rechazado = comentar(ana, "Rechazado", base.plusMinutes(2));
        rechazado.rechazar(diego, base);
        comentarios.flush();

        assertThat(comentarios.visibles(10L, ana.getId(), PageRequest.of(0, 100))).extracting(Comentario::getId)
                .containsSequence(pendiente.getId(), publicado.getId()).doesNotContain(rechazado.getId());
        assertThat(comentarios.visibles(10L, diego.getId(), PageRequest.of(0, 100))).extracting(Comentario::getId)
                .contains(publicado.getId()).doesNotContain(pendiente.getId(), rechazado.getId());
        assertThat(comentarios.visibles(10L, null, PageRequest.of(0, 1))).hasSize(1);
    }

    @Test
    void colaDeModeracionPorEstadoYDenunciados() {
        preparar();
        long pendientesAntes = comentarios.countByEstado(EstadoComentario.PENDIENTE);
        long denunciadosAntes = comentarios.contarPublicadosConDenuncias();
        Comentario pendiente = comentar(ana, "Pendiente", LocalDateTime.now());
        pendiente.retener("filtro");
        Comentario denunciado = comentar(ana, "Denunciado", LocalDateTime.now());
        denuncias.save(new Denuncia(denunciado, diego, MotivoDenuncia.SPAM, LocalDateTime.now()));
        comentarios.flush();

        assertThat(comentarios.countByEstado(EstadoComentario.PENDIENTE)).isEqualTo(pendientesAntes + 1);
        assertThat(comentarios.contarPublicadosConDenuncias()).isEqualTo(denunciadosAntes + 1);
        List<Comentario> cola = comentarios.porEstado(EstadoComentario.PENDIENTE, PageRequest.of(0, 100));
        assertThat(cola).extracting(Comentario::getId).contains(pendiente.getId());
        assertThat(comentarios.publicadosConDenuncias(PageRequest.of(0, 100))).extracting(Comentario::getId)
                .contains(denunciado.getId()).doesNotContain(pendiente.getId());
    }

    @Test
    void buscaDentroDelEventoYBloqueaLaFila() {
        preparar();
        Comentario c = comentar(diego, "Hola", LocalDateTime.now());
        assertThat(comentarios.findByIdAndEventoId(c.getId(), 10L)).isPresent();
        assertThat(comentarios.findByIdAndEventoId(c.getId(), 1L)).isEmpty();
        assertThat(comentarios.bloquear(c.getId())).get().extracting(Comentario::getTexto).isEqualTo("Hola");
        assertThat(comentarios.bloquear(987654L)).isEmpty();
    }
}
