package com.duoc.seguridadcalidad.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.api.dto.AvisoDto;
import com.duoc.seguridadcalidad.api.dto.PerfilRequest;
import com.duoc.seguridadcalidad.api.dto.UsuarioDto;
import com.duoc.seguridadcalidad.api.error.SolicitudInvalidaException;
import com.duoc.seguridadcalidad.api.model.Comentario;
import com.duoc.seguridadcalidad.api.model.Evento;
import com.duoc.seguridadcalidad.api.model.Modalidad;
import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.repository.ComentarioRepository;
import com.duoc.seguridadcalidad.api.repository.EventoRepository;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class PerfilServiceTest {

    @Mock
    UsuarioRepository usuarios;

    @Mock
    EventoRepository eventos;

    @Mock
    ComentarioRepository comentarios;

    @InjectMocks
    PerfilService service;

    Usuario ana;

    @BeforeEach
    void preparar() {
        ana = new Usuario("ana", "ana@correo.cl", "Ana", "hash", "USER");
        ReflectionTestUtils.setField(ana, "id", 1L);
    }

    static Evento evento(String nombre, String juego) {
        Evento e = new Evento(nombre, juego, "Torneo", Modalidad.ONLINE, "Chile", null,
                LocalDateTime.now().plusDays(5), null, "https://x.cl", "Org", "R", "D", "Req", "Ins", null, null,
                LocalDateTime.now());
        ReflectionTestUtils.setField(e, "id", 9L);
        return e;
    }

    @Test
    void devuelveYActualizaElPerfilSinTocarRolNiCorreo() {
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));

        UsuarioDto dto = service.actualizar("ana",
                new PerfilRequest("  Ana   María ", " Celeste ,, Tekken 8 , celeste ,Celeste", "nave", false, true));

        assertThat(dto.nombre()).isEqualTo("Ana María");
        assertThat(dto.juegosInteres()).isEqualTo("Celeste, Tekken 8, celeste");
        assertThat(dto.avatar()).isEqualTo("nave");
        assertThat(dto.notifEventos()).isFalse();
        assertThat(dto.notifComentarios()).isTrue();
        assertThat(dto.rol()).isEqualTo("USER");
        assertThat(dto.email()).isEqualTo("ana@correo.cl");
        assertThat(service.perfil("ana").avatar()).isEqualTo("nave");
    }

    @Test
    void rechazaAvataresFueraDeLaListaYUsuariosInexistentes() {
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        assertThatThrownBy(() -> service.actualizar("ana", new PerfilRequest("Ana", null, "../admin", true, true)))
                .isInstanceOf(SolicitudInvalidaException.class);
        assertThat(ana.getAvatar()).isEqualTo("control");

        when(usuarios.findByUsername("nadie")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.perfil("nadie")).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void juegosVaciosQuedanComoNull() {
        assertThat(PerfilService.normalizarJuegos(null)).isNull();
        assertThat(PerfilService.normalizarJuegos("   ")).isNull();
        assertThat(PerfilService.normalizarJuegos(" , ,")).isNull();
        assertThat(PerfilService.juegos(null)).isEmpty();
        assertThat(PerfilService.juegos(" ")).isEmpty();
        assertThat(PerfilService.juegos("Celeste, ,TEKKEN 8")).containsExactly("celeste", "tekken 8");
    }

    @Test
    void avisosDeEventosDeSusJuegosYDeComentariosEnSusEventos() {
        ana.actualizarPerfil("Ana", "Celeste", "corona", true, true);
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        Evento maraton = evento("Speedrun Maratón", "Celeste");
        when(eventos.proximosDeJuegos(any(), eq(List.of("celeste")), any())).thenReturn(List.of(maraton));
        Usuario diego = new Usuario("diego", "d@correo.cl", "Diego", "hash", "USER");
        Comentario c = new Comentario(maraton, diego, "Voy!", LocalDateTime.now().minusHours(2));
        when(comentarios.recientesEnEventosDe(eq(1L), any(), any())).thenReturn(List.of(c));

        List<AvisoDto> avisos = service.avisos("ana");

        assertThat(avisos).extracting(AvisoDto::tipo).containsExactly("EVENTO", "COMENTARIO");
        assertThat(avisos.get(0).texto()).isEqualTo("Próximo evento de Celeste");
        assertThat(avisos.get(1).texto()).isEqualTo("@diego comentó tu evento");
        assertThat(avisos).allMatch(a -> a.eventoId().equals(9L));
    }

    @Test
    void sinAvisosSiLosDesactivoOSiNoTieneJuegos() {
        ana.actualizarPerfil("Ana", "Celeste", "corona", false, false);
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        assertThat(service.avisos("ana")).isEmpty();

        ana.actualizarPerfil("Ana", null, "corona", true, false);
        assertThat(service.avisos("ana")).isEmpty();
        verify(eventos, never()).proximosDeJuegos(any(), any(), any());
        verify(comentarios, never()).recientesEnEventosDe(any(), any(), any());
    }
}
