package com.duoc.seguridadcalidad.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.api.dto.BannerDto;
import com.duoc.seguridadcalidad.api.dto.EventoDetalle;
import com.duoc.seguridadcalidad.api.dto.EventoResumen;
import com.duoc.seguridadcalidad.api.dto.NuevoEventoRequest;
import com.duoc.seguridadcalidad.api.error.DemasiadasSolicitudesException;
import com.duoc.seguridadcalidad.api.error.SolicitudInvalidaException;
import com.duoc.seguridadcalidad.api.model.Banner;
import com.duoc.seguridadcalidad.api.model.Evento;
import com.duoc.seguridadcalidad.api.model.MedioEvento;
import com.duoc.seguridadcalidad.api.model.Modalidad;
import com.duoc.seguridadcalidad.api.model.SeccionSitio;
import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.repository.BannerRepository;
import com.duoc.seguridadcalidad.api.repository.EventoRepository;
import com.duoc.seguridadcalidad.api.repository.MedioEventoRepository;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;
import com.duoc.seguridadcalidad.api.security.LimiteFrecuencia;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class EventoServiceTest {

    @Mock
    EventoRepository eventos;

    @Mock
    BannerRepository banners;

    @Mock
    UsuarioRepository usuarios;

    @Mock
    MedioEventoRepository medios;

    @Mock
    ComunidadService comunidad;

    @Mock
    LimiteFrecuencia limites;

    EventoService service;
    Usuario ana;

    @BeforeEach
    void preparar() {
        service = new EventoService(eventos, banners, usuarios, medios, comunidad, limites);
        ana = new Usuario("ana", "ana@correo.cl", "Ana", "hash", "USER");
        ReflectionTestUtils.setField(ana, "id", 1L);
    }

    static NuevoEventoRequest evento(String categoria, Modalidad modalidad, String ciudad, String ubicacion,
                                     String enlace) {
        return new NuevoEventoRequest(" Encuentro Retro ", "Tetris", categoria, modalidad, "Chile", ciudad,
                LocalDateTime.now().plusDays(10), ubicacion, enlace, "Club", "Resumen", "Descripcion", "Nada",
                "Gratis", 20, null, null, null, null, null);
    }

    void puedePublicar() {
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        when(limites.intentar(eq("evento:ana"), eq(EventoService.EVENTOS_POR_DIA), any())).thenReturn(true);
    }

    @Test
    void publicaUnEventoOnlineSinDireccion() {
        puedePublicar();
        when(eventos.save(any())).thenAnswer(i -> i.getArgument(0));
        ArgumentCaptor<Evento> guardado = ArgumentCaptor.forClass(Evento.class);

        EventoResumen r = service.publicar(evento(" retro ", Modalidad.ONLINE, null, "Calle 1",
                "https://twitch.tv/canal"), "ana");

        assertThat(r.nombre()).isEqualTo("Encuentro Retro");
        assertThat(r.categoria()).isEqualTo("Retro");
        verify(eventos).save(guardado.capture());
        assertThat(guardado.getValue().getUbicacion()).isNull();
        assertThat(guardado.getValue().getEnlaceAcceso()).isEqualTo("https://twitch.tv/canal");
        assertThat(guardado.getValue().esAutor(ana)).isTrue();
    }

    @Test
    void publicaUnEventoPresencialSinEnlace() {
        puedePublicar();
        when(eventos.save(any())).thenAnswer(i -> i.getArgument(0));
        ArgumentCaptor<Evento> guardado = ArgumentCaptor.forClass(Evento.class);

        service.publicar(evento("LAN PARTY", Modalidad.PRESENCIAL, "Talca", "Gimnasio", "https://x.cl"), "ana");

        verify(eventos).save(guardado.capture());
        assertThat(guardado.getValue().getEnlaceAcceso()).isNull();
        assertThat(guardado.getValue().getCategoria()).isEqualTo("LAN Party");
    }

    @Test
    void rechazaDatosQueNoCumplenLasReglas() {
        puedePublicar();
        assertThatThrownBy(() -> service.publicar(evento("Fiesta", Modalidad.ONLINE, null, null, "https://a.cl"), "ana"))
                .isInstanceOf(SolicitudInvalidaException.class).hasMessage("La categoría no es válida");
        assertThatThrownBy(() -> service.publicar(evento("Torneo", Modalidad.PRESENCIAL, null, "Calle", null), "ana"))
                .isInstanceOf(SolicitudInvalidaException.class);
        assertThatThrownBy(() -> service.publicar(evento("Torneo", Modalidad.PRESENCIAL, "Talca", " ", null), "ana"))
                .isInstanceOf(SolicitudInvalidaException.class);
        assertThatThrownBy(() -> service.publicar(evento("Torneo", Modalidad.ONLINE, null, null, null), "ana"))
                .isInstanceOf(SolicitudInvalidaException.class);
        assertThatThrownBy(() -> service.publicar(evento("Torneo", Modalidad.ONLINE, null, null, "http://a.cl"), "ana"))
                .isInstanceOf(SolicitudInvalidaException.class);
    }

    @Test
    void limitaEventosPorDiaYExigeUsuario() {
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        when(limites.intentar(eq("evento:ana"), eq(10), any())).thenReturn(false);
        assertThatThrownBy(() -> service.publicar(evento("Torneo", Modalidad.ONLINE, null, null, "https://a.cl"), "ana"))
                .isInstanceOf(DemasiadasSolicitudesException.class);
        when(usuarios.findByUsername("nadie")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.publicar(evento("Torneo", Modalidad.ONLINE, null, null, "https://a.cl"),
                "nadie")).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.publicadosPor("nadie")).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void soloAceptaEnlacesHttpsConServidor() {
        assertThat(EventoService.esEnlaceHttps("https://discord.gg/abc")).isTrue();
        assertThat(EventoService.esEnlaceHttps("HTTPS://ejemplo.cl")).isTrue();
        assertThat(EventoService.esEnlaceHttps("http://ejemplo.cl")).isFalse();
        assertThat(EventoService.esEnlaceHttps("javascript:alert(1)")).isFalse();
        assertThat(EventoService.esEnlaceHttps("https:///sin-servidor")).isFalse();
        assertThat(EventoService.esEnlaceHttps("https://con espacios")).isFalse();
    }

    @Test
    void detalleSegunQuienConsulta() {
        Evento propio = mock(Evento.class);
        when(eventos.findById(2L)).thenReturn(Optional.of(propio));
        when(propio.esAutor(ana)).thenReturn(true);
        when(propio.getFotos()).thenReturn(List.of());
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        MedioEvento medio = new MedioEvento(propio, ana, MedioEvento.Tipo.FOTO, "a.png", "image/png", 10, "Afiche",
                LocalDateTime.now());
        when(medios.findByEventoIdOrderBySubidoEnAsc(2L)).thenReturn(List.of(medio));

        EventoDetalle d = service.detalle(2L, "ana").orElseThrow();
        assertThat(d.editable()).isTrue();
        assertThat(d.medios()).singleElement().satisfies(m -> assertThat(m.tipo()).isEqualTo("FOTO"));

        // Usuario que ya no existe: ve el evento pero no lo puede editar
        when(usuarios.findByUsername("borrado")).thenReturn(Optional.empty());
        assertThat(service.detalle(2L, "borrado").orElseThrow().editable()).isFalse();

        when(eventos.findById(99L)).thenReturn(Optional.empty());
        assertThat(service.detalle(99L, "ana")).isEmpty();
    }

    @Test
    void detalleEditableParaAdminPeroNoParaOtroUsuario() {
        Evento ajeno = mock(Evento.class);
        when(eventos.findById(3L)).thenReturn(Optional.of(ajeno));
        when(ajeno.getFotos()).thenReturn(List.of());
        Usuario admin = new Usuario("admin", "admin@correo.cl", "Admin", "hash", "ADMIN");
        when(usuarios.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));

        assertThat(service.detalle(3L, "admin").orElseThrow().editable()).isTrue();
        assertThat(service.detalle(3L, "ana").orElseThrow().editable()).isFalse();
    }

    @Test
    void portadaYFiltrosUsanLosRepositorios() {
        when(eventos.findAllByOrderByPublicadoEnDesc(any())).thenReturn(List.of());
        when(eventos.findByFechaHoraAfterOrderByPopularidadDesc(any(), any())).thenReturn(List.of());
        when(eventos.findByDestacadoTrueOrderByFechaHoraAsc()).thenReturn(List.of());
        when(banners.publicablesEnInicio()).thenReturn(List.of());
        when(eventos.findByFechaHoraAfterOrderByFechaHoraAsc(any(), any())).thenReturn(List.of());
        when(comunidad.muro()).thenReturn(List.of());
        assertThat(service.portada().recientes()).isEmpty();
        assertThat(service.portada().proximos()).isEmpty();

        when(eventos.videojuegos()).thenReturn(List.of("Tetris"));
        assertThat(service.filtros().videojuegos()).containsExactly("Tetris");
        assertThat(service.filtros().categoriasPublicables()).isEqualTo(EventoService.CATEGORIAS);

        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        when(eventos.findByAutorIdOrderByFechaHoraAsc(1L)).thenReturn(List.of());
        assertThat(service.publicadosPor("ana")).isEmpty();
    }

    @Test
    void publicaConServiciosYExpositores() {
        puedePublicar();
        when(eventos.save(any())).thenAnswer(i -> i.getArgument(0));
        ArgumentCaptor<Evento> guardado = ArgumentCaptor.forClass(Evento.class);
        NuevoEventoRequest r = new NuevoEventoRequest("Feria", "Tetris", "Retro", Modalidad.PRESENCIAL, "Chile",
                "Talca", LocalDateTime.now().plusDays(3), "Plaza", null, "Club", "Resumen", "Desc", "Req", "Ins", null,
                true, null, Boolean.TRUE, false, " Estudio Pudú \n\n Club  Retro \nEstudio Pudú");

        service.publicar(r, "ana");

        verify(eventos).save(guardado.capture());
        Evento e = guardado.getValue();
        assertThat(e.isEstacionamiento()).isTrue();
        assertThat(e.isLocomocion()).isFalse();
        assertThat(e.isComida()).isTrue();
        assertThat(e.isAlojamiento()).isFalse();
        assertThat(e.listaExpositores()).containsExactly("Estudio Pudú", "Club Retro");
    }

    @Test
    void limitaLaCantidadDeExpositores() {
        assertThat(EventoService.expositores(null)).isNull();
        assertThat(EventoService.expositores(" \n ")).isNull();
        String muchos = String.join("\n", IntStream.rangeClosed(1, EventoService.MAX_EXPOSITORES + 1)
                .mapToObj(i -> "Expositor " + i).toList());
        assertThatThrownBy(() -> EventoService.expositores(muchos))
                .isInstanceOf(SolicitudInvalidaException.class);
    }

    @Test
    void publicidadPorSeccionYMarcasPresentesEnElDetalle() {
        Banner b = mock(Banner.class);
        when(b.getMarca()).thenReturn("NeonByte");
        when(banners.publicablesEnInicio()).thenReturn(List.of(b));
        when(banners.publicablesEnBusqueda()).thenReturn(List.of(b));
        when(banners.publicablesEnEventos()).thenReturn(List.of());
        assertThat(service.publicidad(SeccionSitio.INICIO)).hasSize(1);
        assertThat(service.publicidad(SeccionSitio.BUSQUEDA))
                .extracting(BannerDto::marca).containsExactly("NeonByte");
        assertThat(service.publicidad(SeccionSitio.EVENTOS)).isEmpty();

        Evento e = mock(Evento.class);
        when(eventos.findById(6L)).thenReturn(Optional.of(e));
        when(e.getFotos()).thenReturn(List.of());
        when(e.listaExpositores()).thenReturn(List.of("Club Retro"));
        when(banners.presentesEn(6L)).thenReturn(List.of(b));
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));

        EventoDetalle d = service.detalle(6L, "ana").orElseThrow();

        assertThat(d.marcasPresentes()).extracting(BannerDto::marca)
                .containsExactly("NeonByte");
        assertThat(d.publicidad()).isEmpty();
        assertThat(d.expositores()).containsExactly("Club Retro");
    }

    @Test
    void unEventoRechazadoNoGastaElCupoDelDia() {
        puedePublicar();
        assertThatThrownBy(() -> service.publicar(evento("no-existe", Modalidad.ONLINE, null, null,
                "https://twitch.tv/x"), "ana")).isInstanceOf(SolicitudInvalidaException.class);
        verify(limites).liberar("evento:ana");
    }

    @Test
    void losServiciosVanEnElMismoInsert() {
        puedePublicar();
        // El usuario de MySQL no puede hacer UPDATE en eventos: al guardar ya tienen que venir los servicios
        when(eventos.save(any())).thenAnswer(i -> {
            Evento e = i.getArgument(0);
            assertThat(e.isEstacionamiento()).isTrue();
            assertThat(e.listaExpositores()).containsExactly("Club Retro");
            return e;
        });
        service.publicar(new NuevoEventoRequest("Feria", "Tetris", "Retro", Modalidad.ONLINE, "Chile", null,
                LocalDateTime.now().plusDays(3), null, "https://twitch.tv/x", "Club", "Resumen", "Desc", "Req",
                "Ins", null, true, false, false, false, "Club Retro"), "ana");
        verify(eventos).save(any());
    }
}
