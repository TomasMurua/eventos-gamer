package com.duoc.seguridadcalidad.api.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.api.dto.EventoDetalle.ComentarioDto;
import com.duoc.seguridadcalidad.api.dto.EventoDetalle.Comunidad;
import com.duoc.seguridadcalidad.api.dto.EventoDetalle.Medio;
import com.duoc.seguridadcalidad.api.model.Evento;
import com.duoc.seguridadcalidad.api.model.FotoEvento;
import com.duoc.seguridadcalidad.api.model.Modalidad;
import com.duoc.seguridadcalidad.api.model.Usuario;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class EventoDetalleTest {

    static Evento evento(Usuario autor) {
        return new Evento("Torneo Online", "Valorant", "Torneo", Modalidad.ONLINE, "Peru", null,
                LocalDateTime.of(2027, 1, 10, 20, 0), null, "https://twitch.tv/x", "Liga", "Resumen", "Descripcion",
                "Requisitos", "Inscripcion", null, autor, LocalDateTime.now());
    }

    @Test
    void eventoCargadoPorElEquipoNoTieneAutor() {
        Comunidad comunidad = new Comunidad(null, 0, null, List.of(), 0);
        EventoDetalle d = EventoDetalle.de(evento(null), false, List.of(), comunidad, List.of(), List.of());
        assertThat(d.autor()).isNull();
        assertThat(d.enlaceAcceso()).isEqualTo("https://twitch.tv/x");
        assertThat(d.ciudad()).isNull();
        assertThat(d.editable()).isFalse();
        assertThat(d.comunidad()).isSameAs(comunidad);
    }

    @Test
    void incluyeFotosMediosYComentarios() {
        Usuario ana = new Usuario("ana", "ana@correo.cl", "Ana", "hash", "USER");
        Evento e = evento(ana);
        FotoEvento foto = mock(FotoEvento.class);
        when(foto.getUrl()).thenReturn("/img/a.svg");
        when(foto.getDescripcion()).thenReturn("Afiche");
        e.getFotos().add(foto);
        ComentarioDto comentario = new ComentarioDto(1L, "diego", "Hola", LocalDateTime.now(), false, "PUBLICADO", true);

        EventoDetalle d = EventoDetalle.de(e, true, List.of(new Medio(7L, "VIDEO", "Trailer")),
                new Comunidad(4.5, 2, 5, List.of(comentario), 1), List.of(), List.of());

        assertThat(d.autor()).isEqualTo("ana");
        assertThat(d.editable()).isTrue();
        assertThat(d.fotos()).containsExactly(new EventoDetalle.Foto("/img/a.svg", "Afiche"));
        assertThat(d.medios()).extracting(Medio::tipo).containsExactly("VIDEO");
        assertThat(d.comunidad().comentarios().get(0).denunciable()).isTrue();
        assertThat(d.comunidad().promedio()).isEqualTo(4.5);
    }

    @Test
    void incluyeServiciosExpositoresYMarcas() {
        Evento e = evento(null);
        e.definirServicios(true, true, false, false, "Estudio Pudú\nClub Retro");
        BannerDto marca = new BannerDto("NeonByte", "Periféricos", "Tecnología");
        BannerDto aviso = new BannerDto("Fibra Ultra", "Internet", "Conectividad");

        EventoDetalle d = EventoDetalle.de(e, false, List.of(), new Comunidad(null, 0, null, List.of(), 0),
                List.of(marca), List.of(aviso));

        assertThat(d.servicios()).isEqualTo(new EventoDetalle.Servicios(true, true, false, false));
        assertThat(d.expositores()).containsExactly("Estudio Pudú", "Club Retro");
        assertThat(d.marcasPresentes()).containsExactly(marca);
        assertThat(d.publicidad()).containsExactly(aviso);
    }
}
