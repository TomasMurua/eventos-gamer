package com.duoc.seguridadcalidad.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.duoc.seguridadcalidad.backend.Dtos.Banner;
import com.duoc.seguridadcalidad.backend.Dtos.ColaModeracion;
import com.duoc.seguridadcalidad.backend.Dtos.Comentario;
import com.duoc.seguridadcalidad.backend.Dtos.ComentarioModeracion;
import com.duoc.seguridadcalidad.backend.Dtos.Compartido;
import com.duoc.seguridadcalidad.backend.Dtos.Comunidad;
import com.duoc.seguridadcalidad.backend.Dtos.DenunciaRespuesta;
import com.duoc.seguridadcalidad.backend.Dtos.ErrorApi;
import com.duoc.seguridadcalidad.backend.Dtos.EventoDetalle;
import com.duoc.seguridadcalidad.backend.Dtos.EventoResumen;
import com.duoc.seguridadcalidad.backend.Dtos.Filtros;
import com.duoc.seguridadcalidad.backend.Dtos.Foto;
import com.duoc.seguridadcalidad.backend.Dtos.LoginResponse;
import com.duoc.seguridadcalidad.backend.Dtos.Medio;
import com.duoc.seguridadcalidad.backend.Dtos.Portada;
import com.duoc.seguridadcalidad.backend.Dtos.RegistroResponse;
import com.duoc.seguridadcalidad.backend.Dtos.Usuario;
import com.duoc.seguridadcalidad.backend.Dtos.UsuarioAdmin;
import java.lang.reflect.Modifier;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Estructuras de la API del backend y los metodos que usan las plantillas. */
class DtosTest {

    static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 14, 10, 0);

    static EventoResumen resumen(String modalidad, String ciudad) {
        return new EventoResumen(1L, "Fest", "Varios", "Convención", modalidad, "Chile", ciudad, FECHA, "Resumen",
                10, false, null);
    }

    static EventoDetalle detalle(String modalidad) {
        return new EventoDetalle(1L, "Fest", "Varios", "Convención", modalidad, "Chile", null, FECHA, null, null,
                "Org", "Desc", "Req", "Insc", null, 10, List.of(), "ana", true, List.of(),
                new Comunidad(null, 0, null, List.of(), 0), null, List.of(), List.of(), List.of());
    }

    @Test
    void lugarDeUnEventoPresencialIncluyeLaCiudad() {
        assertThat(resumen("PRESENCIAL", "Santiago").lugar()).isEqualTo("Santiago, Chile");
    }

    @Test
    void lugarDeUnEventoSinCiudadEsSoloElPais() {
        assertThat(resumen("ONLINE", null).lugar()).isEqualTo("Chile");
    }

    @Test
    void soloLaModalidadOnlineCuentaComoOnline() {
        assertThat(resumen("ONLINE", null).online()).isTrue();
        assertThat(resumen("PRESENCIAL", "Santiago").online()).isFalse();
        assertThat(resumen(null, null).online()).isFalse();
        assertThat(detalle("ONLINE").online()).isTrue();
        assertThat(detalle("online").online()).isFalse();
    }

    @Test
    void medioEsVideoSoloConTipoVideo() {
        assertThat(new Medio(5L, "VIDEO", "Final").video()).isTrue();
        assertThat(new Medio(6L, "FOTO", "Afiche").video()).isFalse();
        assertThat(new Medio(7L, null, null).video()).isFalse();
    }

    @Test
    void comentarioPendienteQuedaEnRevision() {
        assertThat(new Comentario(1L, "ana", "Hola", FECHA, true, "PENDIENTE", false).enRevision()).isTrue();
        assertThat(new Comentario(2L, "ana", "Hola", FECHA, true, "PUBLICADO", true).enRevision()).isFalse();
    }

    @Test
    void soloElRolAdminEsAdministrador() {
        assertThat(new UsuarioAdmin(1L, "admin", "a@b.cl", "Admin", "ADMIN", true, FECHA, 0).admin()).isTrue();
        assertThat(new UsuarioAdmin(2L, "ana", "a@b.cl", "Ana", "USER", true, FECHA, 4).admin()).isFalse();
    }

    @Test
    void lasRespuestasSeComparanPorValor() {
        LoginResponse una = new LoginResponse("jwt", "Bearer", 1800, "ana", "Ana Rojas", "USER");
        LoginResponse otra = new LoginResponse("jwt", "Bearer", 1800, "ana", "Ana Rojas", "USER");

        assertThat(una).isEqualTo(otra).hasSameHashCodeAs(otra);
        assertThat(una).isNotEqualTo(new LoginResponse("jwt", "Bearer", 1800, "ana", "Ana Rojas", "ADMIN"));
        assertThat(new RegistroResponse("camila", "Camila Soto")).isEqualTo(new RegistroResponse("camila",
                "Camila Soto"));
    }

    @Test
    void portadaAgrupaLasSeccionesDelInicio() {
        EventoResumen evento = resumen("PRESENCIAL", "Santiago");
        Banner banner = new Banner("NeonByte", "Periféricos para ganar", "Periféricos");
        Compartido compartido = new Compartido(1L, "Fest", "diego", "Vamos", FECHA);

        Portada portada = new Portada(List.of(evento), List.of(), List.of(evento), List.of(banner),
                List.of(compartido), List.of());

        assertThat(portada.recientes()).containsExactly(evento);
        assertThat(portada.populares()).isEmpty();
        assertThat(portada.destacados()).containsExactly(evento);
        assertThat(portada.banners()).extracting(Banner::marca, Banner::rubro)
                .containsExactly(tuple("NeonByte", "Periféricos"));
        assertThat(portada.compartidos()).extracting(Compartido::eventoId, Compartido::mensaje)
                .containsExactly(tuple(1L, "Vamos"));
    }

    @Test
    void detalleIncluyeFotosMediosYComunidad() {
        Comentario comentario = new Comentario(7L, "diego", "¿Hay free play?", FECHA, false, "PUBLICADO", true);
        EventoDetalle evento = new EventoDetalle(1L, "Fest", "Varios", "Convención", "PRESENCIAL", "Chile",
                "Santiago", FECHA, "Espacio Riesco", null, "Org", "Desc", "Req", "Insc", 4000, 980,
                List.of(new Foto("/img/a.svg", "Pabellón")), null, false, List.of(new Medio(5L, "VIDEO", "Final")),
                new Comunidad(4.5, 2, 5, List.of(comentario), 1), null, List.of(), List.of(), List.of());

        assertThat(evento.fotos()).extracting(Foto::url).containsExactly("/img/a.svg");
        assertThat(evento.cupos()).isEqualTo(4000);
        assertThat(evento.editable()).isFalse();
        assertThat(evento.comunidad().miValoracion()).isEqualTo(5);
        assertThat(evento.comunidad().comentarios()).singleElement().satisfies(c -> {
            assertThat(c.denunciable()).isTrue();
            assertThat(c.eliminable()).isFalse();
        });
    }

    @Test
    void colaDeModeracionTraeLosTotalesYLasDenunciasPorMotivo() {
        ComentarioModeracion comentario = new ComentarioModeracion(7L, 1L, "Fest", "diego", "Texto", FECHA,
                "RECHAZADO", "Filtro automático", Map.of("OFENSIVO", 2L), 2, "admin", FECHA.plusHours(1));

        ColaModeracion cola = new ColaModeracion("RECHAZADOS", 3, 1, 1, List.of(comentario));

        assertThat(cola.vista()).isEqualTo("RECHAZADOS");
        assertThat(cola.pendientes() + cola.denunciados() + cola.rechazados()).isEqualTo(5);
        assertThat(cola.comentarios()).singleElement().satisfies(c -> {
            assertThat(c.denuncias()).containsEntry("OFENSIVO", 2L);
            assertThat(c.totalDenuncias()).isEqualTo(2);
            assertThat(c.moderadoPor()).isEqualTo("admin");
            assertThat(c.motivoRevision()).isEqualTo("Filtro automático");
        });
    }

    @Test
    void errorDeLaApiTraeElMensajeDeCadaCampo() {
        ErrorApi error = new ErrorApi(400, "Hay datos inválidos", Map.of("email", "El correo no es válido"));

        assertThat(error.status()).isEqualTo(400);
        assertThat(error.errores()).containsEntry("email", "El correo no es válido");
    }

    @Test
    void filtrosUsuarioYDenunciaGuardanLoQueEnviaLaApi() {
        Filtros filtros = new Filtros(List.of("Tekken 8"), List.of("Torneo"), List.of("Chile"), List.of("Santiago"),
                List.of("Torneo"));
        Usuario usuario = new Usuario("ana", "ana@eventosgamer.cl", "Ana Rojas", "USER", null, "control", true, true);

        assertThat(filtros.categoriasPublicables()).containsExactly("Torneo");
        assertThat(usuario.juegosInteres()).isNull();
        assertThat(new DenunciaRespuesta(true).comentarioOculto()).isTrue();
    }

    @Test
    void dtosSoloAgrupaLosRecordsYNoSeInstancia() throws Exception {
        assertThat(Modifier.isFinal(Dtos.class.getModifiers())).isTrue();
        assertThat(Modifier.isPrivate(Dtos.class.getDeclaredConstructor().getModifiers())).isTrue();
    }

    @Test
    void serviciosDisponiblesEnOrden() {
        assertThat(new Dtos.Servicios(true, true, true, true).disponibles()).containsExactly("Estacionamiento",
                "Locomoción colectiva para llegar", "Servicio de comidas", "Alojamiento cercano");
        assertThat(new Dtos.Servicios(false, false, false, false).disponibles()).isEmpty();
        Dtos.EventoDetalle sinServicios = new Dtos.EventoDetalle(1L, "E", "J", "C", "ONLINE", "Chile", null, null,
                null, null, "O", "D", "R", "I", null, 0, List.of(), null, false, List.of(), null, null, List.of(),
                List.of(), List.of());
        assertThat(sinServicios.serviciosDisponibles()).isEmpty();
        Dtos.EventoDetalle conServicios = new Dtos.EventoDetalle(1L, "E", "J", "C", "ONLINE", "Chile", null, null,
                null, null, "O", "D", "R", "I", null, 0, List.of(), null, false, List.of(), null,
                new Dtos.Servicios(false, true, false, false), List.of("Club"), List.of(), List.of());
        assertThat(conServicios.serviciosDisponibles()).containsExactly("Locomoción colectiva para llegar");
    }

    @Test
    void rolVisibleYSeccionesDeUnaMarca() {
        assertThat(new Dtos.Usuario("a", "e", "n", "ADMIN", null, "control", true, true).rolVisible())
                .isEqualTo("Administrador");
        assertThat(new Dtos.Usuario("a", "e", "n", "EMPRESA", null, "control", true, true).rolVisible())
                .isEqualTo("Empresa");
        assertThat(new Dtos.Usuario("a", "e", "n", "USER", null, "control", true, true).rolVisible())
                .isEqualTo("Usuario");
        assertThat(new Dtos.Usuario("a", "e", "n", null, null, "control", true, true).rolVisible())
                .isEqualTo("Usuario");

        assertThat(new Dtos.Marca(1L, "M", "m", "r", true, true, true, true, List.of()).secciones())
                .containsExactly("Inicio", "Búsqueda", "Páginas de eventos");
        assertThat(new Dtos.Marca(1L, "M", "m", "r", true, false, false, false, List.of()).secciones()).isEmpty();
        assertThat(new Dtos.UsuarioAdmin(1L, "n", "e", "N", "EMPRESA", true, null, 0).empresa()).isTrue();
        assertThat(new Dtos.UsuarioAdmin(1L, "n", "e", "N", "USER", true, null, 0).empresa()).isFalse();
        assertThat(new Dtos.Aviso("EVENTO", "t", 1L, "E", null).tipo()).isEqualTo("EVENTO");
    }
}
