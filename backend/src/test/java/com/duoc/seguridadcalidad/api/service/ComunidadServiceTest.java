package com.duoc.seguridadcalidad.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.api.dto.EventoDetalle.ComentarioDto;
import com.duoc.seguridadcalidad.api.dto.EventoDetalle.Comunidad;
import com.duoc.seguridadcalidad.api.error.ConflictoException;
import com.duoc.seguridadcalidad.api.error.DemasiadasSolicitudesException;
import com.duoc.seguridadcalidad.api.error.SolicitudInvalidaException;
import com.duoc.seguridadcalidad.api.model.Comentario;
import com.duoc.seguridadcalidad.api.model.Compartido;
import com.duoc.seguridadcalidad.api.model.Evento;
import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.model.Valoracion;
import com.duoc.seguridadcalidad.api.repository.ComentarioRepository;
import com.duoc.seguridadcalidad.api.repository.CompartidoRepository;
import com.duoc.seguridadcalidad.api.repository.DenunciaRepository;
import com.duoc.seguridadcalidad.api.repository.EventoRepository;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;
import com.duoc.seguridadcalidad.api.repository.ValoracionRepository;
import com.duoc.seguridadcalidad.api.security.LimiteFrecuencia;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ComunidadServiceTest {

    @Mock
    EventoRepository eventos;

    @Mock
    UsuarioRepository usuarios;

    @Mock
    ComentarioRepository comentarios;

    @Mock
    ValoracionRepository valoraciones;

    @Mock
    CompartidoRepository compartidos;

    @Mock
    DenunciaRepository denuncias;

    ComunidadService service;
    Evento evento;
    Usuario ana;
    Usuario diego;
    Usuario admin;

    static Usuario usuario(long id, String username, String rol) {
        Usuario u = new Usuario(username, username + "@correo.cl", username, "hash", rol);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    @BeforeEach
    void preparar() {
        // Limitador y filtro reales: son clases sin base de datos
        service = new ComunidadService(eventos, usuarios, comentarios, valoraciones, compartidos,
                new LimiteFrecuencia(), new FiltroComentarios(List.of("idiota"), List.of("vendo droga")), denuncias);
        evento = mock(Evento.class);
        ana = usuario(1, "ana", "USER");
        diego = usuario(2, "diego", "USER");
        admin = usuario(3, "admin", "ADMIN");
    }

    @Test
    void comentarioVacioNoSeGuarda() {
        assertThatThrownBy(() -> service.comentar(1L, "ana", " \u0007 ")).isInstanceOf(SolicitudInvalidaException.class);
        assertThatThrownBy(() -> service.comentar(1L, "ana", null)).isInstanceOf(SolicitudInvalidaException.class);
    }

    @Test
    void comentarioOfensivoQuedaPendienteYElLimiteFrenaElSpam() {
        when(eventos.findById(1L)).thenReturn(Optional.of(evento));
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        when(comentarios.save(any())).thenAnswer(i -> i.getArgument(0));

        ComentarioDto limpio = service.comentar(1L, "ana", "  Nos vemos alla  ");
        assertThat(limpio.texto()).isEqualTo("Nos vemos alla");
        assertThat(limpio.estado()).isEqualTo("PUBLICADO");
        assertThat(limpio.eliminable()).isTrue();

        ComentarioDto retenido = service.comentar(1L, "ana", "Que IDIOTAAA");
        assertThat(retenido.estado()).isEqualTo("PENDIENTE");

        for (int i = 0; i < 3; i++) {
            service.comentar(1L, "ana", "Mensaje " + i);
        }
        assertThatThrownBy(() -> service.comentar(1L, "ana", "Uno de mas"))
                .isInstanceOf(DemasiadasSolicitudesException.class);
    }

    @Test
    void comentarioEnEventoInexistenteOSinUsuario() {
        when(eventos.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.comentar(99L, "diego", "Hola")).isInstanceOf(ResponseStatusException.class);
        when(eventos.findById(1L)).thenReturn(Optional.of(evento));
        when(usuarios.findByUsername("fantasma")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.comentar(1L, "fantasma", "Hola")).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void soloElAutorOUnAdminBorranComentarios() {
        Comentario c = new Comentario(evento, ana, "Hola", LocalDateTime.now());
        when(comentarios.bloquearEnEvento(5L, 1L)).thenReturn(Optional.of(c));
        when(usuarios.findByUsername("diego")).thenReturn(Optional.of(diego));
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        when(usuarios.findByUsername("admin")).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.eliminarComentario(1L, 5L, "diego")).isInstanceOf(AccessDeniedException.class);
        verify(comentarios, never()).delete(any());
        service.eliminarComentario(1L, 5L, "ana");
        service.eliminarComentario(1L, 5L, "admin");
        verify(comentarios, org.mockito.Mockito.times(2)).delete(c);

        when(comentarios.bloquearEnEvento(6L, 1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.eliminarComentario(1L, 6L, "ana")).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void elAutorNoBorraUnComentarioEnRevisionNiRechazado() {
        Comentario retenido = new Comentario(evento, ana, "Amenaza retenida", LocalDateTime.now());
        retenido.retener("Filtro automático");
        Comentario rechazado = new Comentario(evento, ana, "Ya rechazado", LocalDateTime.now());
        rechazado.rechazar(admin, LocalDateTime.now());
        when(comentarios.bloquearEnEvento(7L, 1L)).thenReturn(Optional.of(retenido));
        when(comentarios.bloquearEnEvento(8L, 1L)).thenReturn(Optional.of(rechazado));
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        when(usuarios.findByUsername("admin")).thenReturn(Optional.of(admin));

        // La evidencia queda hasta que decida un administrador
        assertThatThrownBy(() -> service.eliminarComentario(1L, 7L, "ana")).isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("revisión");
        assertThatThrownBy(() -> service.eliminarComentario(1L, 8L, "ana")).isInstanceOf(ResponseStatusException.class);
        verify(comentarios, never()).delete(any());

        service.eliminarComentario(1L, 7L, "admin");
        verify(comentarios).delete(retenido);
    }

    @Test
    void elAutorNoBorraUnComentarioConDenunciasSinRevisar() {
        Usuario admin = usuario(3, "admin", "ADMIN");
        Comentario denunciado = new Comentario(evento, ana, "Nos vemos", LocalDateTime.now());
        when(comentarios.bloquearEnEvento(9L, 1L)).thenReturn(Optional.of(denunciado));
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        when(usuarios.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(denuncias.countByComentarioId(denunciado.getId())).thenReturn(1L);

        assertThatThrownBy(() -> service.eliminarComentario(1L, 9L, "ana")).isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("denuncias");
        verify(comentarios, never()).delete(any());
        // El administrador si puede, despues de revisarlo
        service.eliminarComentario(1L, 9L, "admin");
        verify(comentarios).delete(denunciado);
    }

    @Test
    void valorarCreaOCambiaLaValoracion() {
        when(eventos.findById(1L)).thenReturn(Optional.of(evento));
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        when(valoraciones.findByEventoIdAndUsuarioId(1L, 1L)).thenReturn(Optional.empty());
        service.valorar(1L, "ana", 4);
        verify(valoraciones).save(any(Valoracion.class));

        Valoracion existente = new Valoracion(evento, ana, 2, LocalDateTime.now());
        when(valoraciones.findByEventoIdAndUsuarioId(1L, 1L)).thenReturn(Optional.of(existente));
        service.valorar(1L, "ana", 5);
        assertThat(existente.getPuntaje()).isEqualTo(5);
    }

    @Test
    void compartirUnaSolaVezPorEvento() {
        when(eventos.findById(1L)).thenReturn(Optional.of(evento));
        when(evento.getId()).thenReturn(1L);
        when(evento.getNombre()).thenReturn("Evento");
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        when(compartidos.existsByEventoIdAndUsuarioId(1L, 1L)).thenReturn(false);
        when(compartidos.save(any())).thenAnswer(i -> i.getArgument(0));

        var dto = service.compartir(1L, "ana", "  ");
        assertThat(dto.mensaje()).isNull();
        assertThat(dto.usuario()).isEqualTo("ana");

        when(compartidos.existsByEventoIdAndUsuarioId(1L, 1L)).thenReturn(true);
        assertThatThrownBy(() -> service.compartir(1L, "ana", "Otra vez")).isInstanceOf(ConflictoException.class);
    }

    @Test
    void elMensajeDelMuroPasaPorElFiltro() {
        when(eventos.findById(1L)).thenReturn(Optional.of(evento));
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        when(compartidos.existsByEventoIdAndUsuarioId(1L, 1L)).thenReturn(false);

        // El muro sale en la portada publica sin revision previa: lo que el filtro retendria no se publica
        assertThatThrownBy(() -> service.compartir(1L, "ana", "Vayan, el organizador es un idiota"))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessageContaining("normas de la comunidad");
        verify(compartidos, never()).save(any());
    }

    @Test
    void muroMuestraLosCompartidosRecientes() {
        when(evento.getId()).thenReturn(4L);
        when(evento.getNombre()).thenReturn("Lanzamiento");
        when(compartidos.recientes(any())).thenReturn(List.of(new Compartido(evento, diego, "Vamos", LocalDateTime.now())));
        assertThat(service.muro()).singleElement().satisfies(c -> {
            assertThat(c.eventoId()).isEqualTo(4L);
            assertThat(c.usuario()).isEqualTo("diego");
        });
    }

    @Test
    void resumenSinValoracionesNiUsuario() {
        when(valoraciones.findByEventoId(1L)).thenReturn(List.of());
        Comentario c = new Comentario(evento, ana, "Hola", LocalDateTime.now());
        when(comentarios.visibles(eq(1L), isNull(), any())).thenReturn(List.of(c));
        when(compartidos.countByEventoId(1L)).thenReturn(0L);

        Comunidad r = service.resumen(1L, null);

        assertThat(r.promedio()).isNull();
        assertThat(r.miValoracion()).isNull();
        // Sin sesion no se puede borrar ni denunciar
        assertThat(r.comentarios()).singleElement().satisfies(dto -> {
            assertThat(dto.eliminable()).isFalse();
            assertThat(dto.denunciable()).isFalse();
        });
    }

    @Test
    void resumenPromedioPropiaValoracionYOrdenCronologico() {
        when(valoraciones.findByEventoId(1L)).thenReturn(List.of(
                new Valoracion(evento, ana, 5, LocalDateTime.now()),
                new Valoracion(evento, diego, 4, LocalDateTime.now()),
                new Valoracion(evento, admin, 4, LocalDateTime.now())));
        Comentario reciente = new Comentario(evento, diego, "Segundo", LocalDateTime.now());
        Comentario antiguo = new Comentario(evento, ana, "Primero", LocalDateTime.now().minusHours(1));
        Comentario pendiente = new Comentario(evento, diego, "En revision", LocalDateTime.now());
        pendiente.retener("filtro");
        when(comentarios.visibles(eq(1L), eq(2L), any())).thenReturn(List.of(pendiente, reciente, antiguo));
        when(compartidos.countByEventoId(1L)).thenReturn(3L);

        Comunidad r = service.resumen(1L, diego);

        assertThat(r.promedio()).isEqualTo(4.3);
        assertThat(r.totalValoraciones()).isEqualTo(3);
        assertThat(r.miValoracion()).isEqualTo(4);
        assertThat(r.compartidos()).isEqualTo(3);
        assertThat(r.comentarios()).extracting(ComentarioDto::texto).containsExactly("Primero", "Segundo", "En revision");
        // El de ana se puede denunciar; los propios se pueden borrar pero no denunciar
        assertThat(r.comentarios().get(0).denunciable()).isTrue();
        assertThat(r.comentarios().get(0).eliminable()).isFalse();
        assertThat(r.comentarios().get(1).eliminable()).isTrue();
        // El propio en revision no se puede denunciar ni borrar (lo decide un administrador)
        assertThat(r.comentarios().get(2).denunciable()).isFalse();
        assertThat(r.comentarios().get(2).eliminable()).isFalse();

        // Un ADMIN puede borrar comentarios ajenos
        when(comentarios.visibles(eq(1L), eq(3L), anyPageable())).thenReturn(List.of(antiguo));
        assertThat(service.resumen(1L, admin).comentarios().get(0).eliminable()).isTrue();
    }

    static org.springframework.data.domain.Pageable anyPageable() {
        return any();
    }

    @Test
    void constantesDeLimites() {
        assertThat(ComunidadService.COMENTARIOS_POR_MINUTO).isEqualTo(5);
        assertThat(ComunidadService.COMENTARIOS_VISIBLES).isEqualTo(100);
    }
}
