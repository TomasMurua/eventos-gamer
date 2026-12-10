package com.duoc.seguridadcalidad.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.api.dto.ColaModeracion;
import com.duoc.seguridadcalidad.api.error.ConflictoException;
import com.duoc.seguridadcalidad.api.error.DemasiadasSolicitudesException;
import com.duoc.seguridadcalidad.api.error.SolicitudInvalidaException;
import com.duoc.seguridadcalidad.api.model.Comentario;
import com.duoc.seguridadcalidad.api.model.Denuncia;
import com.duoc.seguridadcalidad.api.model.EstadoComentario;
import com.duoc.seguridadcalidad.api.model.Evento;
import com.duoc.seguridadcalidad.api.model.MotivoDenuncia;
import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.repository.ComentarioRepository;
import com.duoc.seguridadcalidad.api.repository.DenunciaRepository;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;
import com.duoc.seguridadcalidad.api.security.LimiteFrecuencia;
import com.duoc.seguridadcalidad.api.service.ModeracionService.Vista;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ModeracionServiceTest {

    @Mock
    ComentarioRepository comentarios;

    @Mock
    DenunciaRepository denuncias;

    @Mock
    UsuarioRepository usuarios;

    @Mock
    LimiteFrecuencia limites;

    ModeracionService service;
    Usuario autor;
    Usuario lector;
    Comentario comentario;

    static Usuario usuario(long id, String username) {
        Usuario u = new Usuario(username, username + "@correo.cl", username, "hash", "USER");
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    @BeforeEach
    void preparar() {
        service = new ModeracionService(comentarios, denuncias, usuarios, limites);
        autor = usuario(1, "autor");
        lector = usuario(2, "lector");
        Evento evento = mock(Evento.class);
        comentario = new Comentario(evento, autor, "Hola", LocalDateTime.now());
        ReflectionTestUtils.setField(comentario, "id", 10L);
    }

    void comentarioPublicado() {
        when(comentarios.bloquearEnEvento(10L, 1L)).thenReturn(Optional.of(comentario));
    }

    @Test
    void comentarioDeOtroEventoOBorradoDa404YLaPrimeraLecturaBloquea() {
        when(comentarios.bloquearEnEvento(10L, 1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.denunciar(1L, 10L, "lector", MotivoDenuncia.SPAM))
                .isInstanceOf(ResponseStatusException.class);
        // No hay una lectura sin bloqueo antes: con ella el conteo veria una foto vieja de las denuncias
        verify(comentarios, never()).findByIdAndEventoId(any(), any());
        verify(comentarios, never()).bloquear(any());
    }

    @Test
    void soloSeDenuncianComentariosPublicados() {
        comentarioPublicado();
        comentario.retener("En revision");
        assertThatThrownBy(() -> service.denunciar(1L, 10L, "lector", MotivoDenuncia.SPAM))
                .isInstanceOf(ResponseStatusException.class);
        verify(denuncias, never()).save(any());
    }

    @Test
    void noSeDenunciaUnComentarioPropioNiDosVeces() {
        comentarioPublicado();
        when(usuarios.findByUsername("autor")).thenReturn(Optional.of(autor));
        assertThatThrownBy(() -> service.denunciar(1L, 10L, "autor", MotivoDenuncia.SPAM))
                .isInstanceOf(SolicitudInvalidaException.class);

        when(usuarios.findByUsername("lector")).thenReturn(Optional.of(lector));
        when(denuncias.existsByComentarioIdAndUsuarioId(10L, 2L)).thenReturn(true);
        assertThatThrownBy(() -> service.denunciar(1L, 10L, "lector", MotivoDenuncia.SPAM))
                .isInstanceOf(ConflictoException.class);
    }

    @Test
    void limitaLasDenunciasPorHora() {
        comentarioPublicado();
        when(usuarios.findByUsername("lector")).thenReturn(Optional.of(lector));
        when(limites.intentar("denuncia:lector", ModeracionService.DENUNCIAS_POR_HORA, Duration.ofHours(1)))
                .thenReturn(false);
        assertThatThrownBy(() -> service.denunciar(1L, 10L, "lector", MotivoDenuncia.OFENSIVO))
                .isInstanceOf(DemasiadasSolicitudesException.class);
    }

    @Test
    void conTresDenunciasElComentarioQuedaEnRevision() {
        comentarioPublicado();
        when(usuarios.findByUsername("lector")).thenReturn(Optional.of(lector));
        when(limites.intentar(eq("denuncia:lector"), eq(20), any())).thenReturn(true);

        when(denuncias.contarParaOcultar(eq(10L), any())).thenReturn(2L);
        assertThat(service.denunciar(1L, 10L, "lector", MotivoDenuncia.ILEGAL).comentarioOculto()).isFalse();
        assertThat(comentario.getEstado()).isEqualTo(EstadoComentario.PUBLICADO);

        when(denuncias.contarParaOcultar(eq(10L), any())).thenReturn(3L);
        assertThat(service.denunciar(1L, 10L, "lector", MotivoDenuncia.ILEGAL).comentarioOculto()).isTrue();
        assertThat(comentario.getEstado()).isEqualTo(EstadoComentario.PENDIENTE);
        assertThat(comentario.getMotivoRevision()).isEqualTo("Ocultado por 3 denuncias de usuarios");
    }

    @Test
    void lasDenunciasDeCuentasNuevasNoCuentanParaOcultar() {
        comentarioPublicado();
        when(usuarios.findByUsername("lector")).thenReturn(Optional.of(lector));
        when(limites.intentar(eq("denuncia:lector"), eq(20), any())).thenReturn(true);
        // Hay 5 denuncias en total, pero solo 2 son de cuentas activas con un dia de antiguedad
        when(denuncias.countByComentarioId(10L)).thenReturn(5L);
        ArgumentCaptor<LocalDateTime> limite = ArgumentCaptor.forClass(LocalDateTime.class);
        when(denuncias.contarParaOcultar(eq(10L), limite.capture())).thenReturn(2L);

        assertThat(service.denunciar(1L, 10L, "lector", MotivoDenuncia.OFENSIVO).comentarioOculto()).isFalse();
        assertThat(comentario.getEstado()).isEqualTo(EstadoComentario.PUBLICADO);
        assertThat(limite.getValue()).isBefore(LocalDateTime.now().minusHours(23));
    }

    @Test
    void unComentarioAprobadoNoSeVuelveAOcultarConDenunciasNuevas() {
        comentarioPublicado();
        comentario.aprobar(usuario(9, "admin"), LocalDateTime.now().minusHours(1));
        when(usuarios.findByUsername("lector")).thenReturn(Optional.of(lector));
        when(limites.intentar(eq("denuncia:lector"), eq(20), any())).thenReturn(true);
        when(denuncias.contarParaOcultar(eq(10L), any())).thenReturn(3L);

        // La denuncia se guarda y el comentario aparece en la cola de denunciados, pero sigue publicado
        assertThat(service.denunciar(1L, 10L, "lector", MotivoDenuncia.SPAM).comentarioOculto()).isFalse();
        assertThat(comentario.getEstado()).isEqualTo(EstadoComentario.PUBLICADO);
        verify(denuncias).save(any());
    }

    @Test
    void colaVaciaNoConsultaDenuncias() {
        when(comentarios.porEstado(eq(EstadoComentario.RECHAZADO), any())).thenReturn(List.of());
        when(comentarios.countByEstado(EstadoComentario.PENDIENTE)).thenReturn(4L);
        when(comentarios.contarPublicadosConDenuncias()).thenReturn(1L);
        when(comentarios.countByEstado(EstadoComentario.RECHAZADO)).thenReturn(0L);

        ColaModeracion cola = service.cola(Vista.RECHAZADOS);

        assertThat(cola.vista()).isEqualTo("RECHAZADOS");
        assertThat(cola.pendientes()).isEqualTo(4);
        assertThat(cola.denunciados()).isEqualTo(1);
        assertThat(cola.comentarios()).isEmpty();
        verify(denuncias, never()).deComentarios(anyCollection());
    }

    @Test
    void colaAgrupaLasDenunciasDeCadaComentario() {
        Evento evento = mock(Evento.class);
        when(evento.getId()).thenReturn(1L);
        when(evento.getNombre()).thenReturn("Evento");
        Comentario c = new Comentario(evento, autor, "Texto", LocalDateTime.now());
        ReflectionTestUtils.setField(c, "id", 11L);
        Comentario sinDenuncias = new Comentario(evento, autor, "Otro", LocalDateTime.now());
        ReflectionTestUtils.setField(sinDenuncias, "id", 12L);
        when(comentarios.publicadosConDenuncias(any())).thenReturn(List.of(c, sinDenuncias));
        when(denuncias.deComentarios(List.of(11L, 12L))).thenReturn(List.of(
                new Denuncia(c, lector, MotivoDenuncia.SPAM, LocalDateTime.now()),
                new Denuncia(c, usuario(3, "otro"), MotivoDenuncia.SPAM, LocalDateTime.now())));

        ColaModeracion cola = service.cola(Vista.DENUNCIADOS);

        assertThat(cola.comentarios()).hasSize(2);
        assertThat(cola.comentarios().get(0).totalDenuncias()).isEqualTo(2);
        assertThat(cola.comentarios().get(0).denuncias()).containsEntry(MotivoDenuncia.SPAM, 2L);
        assertThat(cola.comentarios().get(1).totalDenuncias()).isZero();

        when(comentarios.porEstado(eq(EstadoComentario.PENDIENTE), any())).thenReturn(List.of());
        assertThat(service.cola(Vista.PENDIENTES).vista()).isEqualTo("PENDIENTES");
    }

    @Test
    void aprobarRechazarYEliminar() {
        Usuario admin = usuario(9, "admin");
        when(comentarios.bloquear(10L)).thenReturn(Optional.of(comentario));
        when(usuarios.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(denuncias.borrarDeComentario(10L)).thenReturn(2);

        service.rechazar(10L, "admin");
        assertThat(comentario.getEstado()).isEqualTo(EstadoComentario.RECHAZADO);
        assertThat(comentario.getModeradoPor()).isSameAs(admin);

        service.aprobar(10L, "admin");
        assertThat(comentario.getEstado()).isEqualTo(EstadoComentario.PUBLICADO);
        verify(denuncias).borrarDeComentario(10L);

        service.eliminar(10L, "admin");
        verify(comentarios).delete(comentario);

        when(comentarios.bloquear(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.eliminar(99L, "admin")).isInstanceOf(ResponseStatusException.class);
        when(usuarios.findByUsername("fantasma")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.aprobar(10L, "fantasma")).isInstanceOf(AccessDeniedException.class);
    }
}
