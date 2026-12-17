package com.duoc.seguridadcalidad.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.api.dto.MarcaDto;
import com.duoc.seguridadcalidad.api.dto.MarcaRequest;
import com.duoc.seguridadcalidad.api.error.ConflictoException;
import com.duoc.seguridadcalidad.api.error.SolicitudInvalidaException;
import com.duoc.seguridadcalidad.api.model.Banner;
import com.duoc.seguridadcalidad.api.model.Evento;
import com.duoc.seguridadcalidad.api.model.Modalidad;
import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.repository.BannerRepository;
import com.duoc.seguridadcalidad.api.repository.EventoRepository;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class EmpresaServiceTest {

    @Mock
    BannerRepository banners;

    @Mock
    EventoRepository eventos;

    @Mock
    UsuarioRepository usuarios;

    EmpresaService service;
    Usuario neon;
    Evento feria;

    @BeforeEach
    void preparar() {
        service = new EmpresaService(banners, eventos, usuarios, new FiltroComentarios());
        neon = new Usuario("neonbyte", "m@neon.cl", "NeonByte", "hash", "EMPRESA");
        ReflectionTestUtils.setField(neon, "id", 5L);
        feria = new Evento("Feria Retro", "Super Mario World", "Retro", Modalidad.PRESENCIAL, "Chile", "La Serena",
                LocalDateTime.now().plusDays(2), "Plaza", null, "Club", "R", "D", "Req", "Ins", null, null,
                LocalDateTime.now());
        ReflectionTestUtils.setField(feria, "id", 6L);
    }

    static MarcaRequest marca(String nombre, List<Long> eventos) {
        return new MarcaRequest(" " + nombre + " ", "Periféricos para ganar", "Periféricos", true, true, false, false,
                eventos);
    }

    void esEmpresa() {
        when(usuarios.findByUsername("neonbyte")).thenReturn(Optional.of(neon));
    }

    @Test
    void creaUnaMarcaConSusEventos() {
        esEmpresa();
        when(banners.countByEmpresaId(5L)).thenReturn(1L);
        when(eventos.findAllById(Set.of(6L))).thenReturn(List.of(feria));
        when(banners.save(any())).thenAnswer(i -> i.getArgument(0));

        MarcaDto dto = service.crear("neonbyte", marca("NeonByte Audio", List.of(6L, 6L)));

        assertThat(dto.marca()).isEqualTo("NeonByte Audio");
        assertThat(dto.eventos()).extracting(MarcaDto.EventoRef::id).containsExactly(6L);
    }

    @Test
    void limitaLasMarcasPorEmpresa() {
        esEmpresa();
        when(banners.countByEmpresaId(5L)).thenReturn((long) EmpresaService.MAX_MARCAS);
        assertThatThrownBy(() -> service.crear("neonbyte", marca("Otra", null)))
                .isInstanceOf(ConflictoException.class);
        verify(banners, never()).save(any());
    }

    @Test
    void validaEventosTextosYUbicacion() {
        esEmpresa();
        when(banners.countByEmpresaId(5L)).thenReturn(0L);
        when(eventos.findAllById(Set.of(6L, 99L))).thenReturn(List.of(feria));
        assertThatThrownBy(() -> service.crear("neonbyte", marca("NeonByte", List.of(6L, 99L))))
                .isInstanceOf(SolicitudInvalidaException.class).hasMessageContaining("no existe");
        // Texto que el filtro del sitio no deja publicar
        assertThatThrownBy(() -> service.crear("neonbyte", marca("Marca idiota", null)))
                .isInstanceOf(SolicitudInvalidaException.class).hasMessageContaining("normas");
        assertThatThrownBy(() -> service.crear("neonbyte",
                new MarcaRequest(" ", " ", " ", true, true, false, false, null)))
                .isInstanceOf(SolicitudInvalidaException.class).hasMessageContaining("Completa");
        assertThatThrownBy(() -> service.crear("neonbyte",
                new MarcaRequest("NeonByte", "Mensaje", "Rubro", true, false, false, false, List.of())))
                .isInstanceOf(SolicitudInvalidaException.class).hasMessageContaining("sección");
        verify(banners, never()).save(any());
    }

    @Test
    void unaMarcaPausadaPuedeQuedarSinSecciones() {
        esEmpresa();
        when(banners.countByEmpresaId(5L)).thenReturn(0L);
        when(banners.save(any())).thenAnswer(i -> i.getArgument(0));
        MarcaDto dto = service.crear("neonbyte",
                new MarcaRequest("NeonByte", "Mensaje", "Rubro", false, false, false, false, null));
        assertThat(dto.activo()).isFalse();
    }

    @Test
    void soloVeEditaYBorraSusMarcas() {
        esEmpresa();
        Banner propia = new Banner(neon, LocalDateTime.now());
        propia.actualizar("NeonByte", "Mensaje", "Rubro", true, true, false, false, Set.of());
        when(banners.findByIdAndEmpresaId(1L, 5L)).thenReturn(Optional.of(propia));
        when(banners.findByIdAndEmpresaId(2L, 5L)).thenReturn(Optional.empty());
        when(banners.findByEmpresaIdOrderByIdAsc(5L)).thenReturn(List.of(propia));

        assertThat(service.marcas("neonbyte")).extracting(MarcaDto::marca).containsExactly("NeonByte");
        assertThat(service.marca("neonbyte", 1L).marca()).isEqualTo("NeonByte");
        assertThat(service.actualizar("neonbyte", 1L,
                new MarcaRequest("NeonByte Pro", "Nuevo", "Audio", true, false, true, false, null)).marca())
                .isEqualTo("NeonByte Pro");
        service.eliminar("neonbyte", 1L);
        verify(banners).delete(propia);

        // La marca de otra empresa se ve igual que una que no existe
        assertThatThrownBy(() -> service.marca("neonbyte", 2L)).isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("404");
        assertThatThrownBy(() -> service.eliminar("neonbyte", 2L)).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void soloCuentasDeEmpresa() {
        Usuario ana = new Usuario("ana", "a@correo.cl", "Ana", "hash", "USER");
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        when(usuarios.findByUsername("nadie")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.marcas("ana")).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.marcas("nadie")).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void bastaUnaSeccionOUnEventoParaUnaMarcaActiva() {
        esEmpresa();
        when(banners.countByEmpresaId(5L)).thenReturn(0L);
        when(banners.save(any())).thenAnswer(i -> i.getArgument(0));
        when(eventos.findAllById(Set.of(6L))).thenReturn(List.of(feria));

        assertThat(service.crear("neonbyte",
                new MarcaRequest("A", "Mensaje", "Rubro", true, false, true, false, null)).enBusqueda()).isTrue();
        assertThat(service.crear("neonbyte",
                new MarcaRequest("B", "Mensaje", "Rubro", true, false, false, true, null)).enEventos()).isTrue();
        assertThat(service.crear("neonbyte",
                new MarcaRequest("C", "Mensaje", "Rubro", true, false, false, false, List.of(6L))).eventos())
                .hasSize(1);
        assertThatThrownBy(() -> service.crear("neonbyte",
                new MarcaRequest("D", "Mensaje", "Rubro", true, false, false, false, null)))
                .isInstanceOf(SolicitudInvalidaException.class);
    }

    @Test
    void soloEventosQueNoHanOcurridoSalvoLosQueYaTenia() {
        esEmpresa();
        Evento pasado = new Evento("Fest 2026", "Varios", "Convención", Modalidad.PRESENCIAL, "Chile", "Santiago",
                LocalDateTime.now().minusDays(30), "Riesco", null, "Org", "R", "D", "Req", "Ins", null, null,
                LocalDateTime.now().minusDays(60));
        ReflectionTestUtils.setField(pasado, "id", 1L);
        when(banners.countByEmpresaId(5L)).thenReturn(0L);
        when(eventos.findAllById(Set.of(1L))).thenReturn(List.of(pasado));
        assertThatThrownBy(() -> service.crear("neonbyte", marca("NeonByte", List.of(1L))))
                .isInstanceOf(SolicitudInvalidaException.class).hasMessageContaining("todavía no ocurren");

        // Si la marca ya estaba en ese evento, editar otro dato no la obliga a sacarlo
        Banner propia = new Banner(neon, LocalDateTime.now());
        propia.actualizar("NeonByte", "Mensaje", "Rubro", true, true, false, false, Set.of(pasado));
        when(banners.findByIdAndEmpresaId(1L, 5L)).thenReturn(Optional.of(propia));
        assertThat(service.actualizar("neonbyte", 1L, marca("NeonByte Pro", List.of(1L))).eventos()).hasSize(1);
        verify(usuarios).bloquear(5L);
    }
}
