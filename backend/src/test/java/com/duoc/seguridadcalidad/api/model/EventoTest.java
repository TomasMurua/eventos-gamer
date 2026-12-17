package com.duoc.seguridadcalidad.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class EventoTest {

    static Usuario usuario(long id) {
        Usuario u = new Usuario("u" + id, "u" + id + "@correo.cl", "U", "hash", "USER");
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    static Evento evento(Usuario autor) {
        return new Evento("Game Jam", "Juego propio", "Desarrollo", Modalidad.PRESENCIAL, "Chile", "Temuco",
                LocalDateTime.of(2027, 1, 9, 9, 0), "Universidad", null, "Comunidad", "Resumen", "Descripcion",
                "Requisitos", "Inscripcion", 40, autor, LocalDateTime.of(2026, 12, 1, 8, 0));
    }

    @Test
    void guardaLosDatosDelFormulario() {
        Evento e = evento(null);
        assertThat(e.getNombre()).isEqualTo("Game Jam");
        assertThat(e.getVideojuego()).isEqualTo("Juego propio");
        assertThat(e.getCategoria()).isEqualTo("Desarrollo");
        assertThat(e.getModalidad()).isEqualTo(Modalidad.PRESENCIAL);
        assertThat(e.getPais()).isEqualTo("Chile");
        assertThat(e.getCiudad()).isEqualTo("Temuco");
        assertThat(e.getFechaHora()).isEqualTo(LocalDateTime.of(2027, 1, 9, 9, 0));
        assertThat(e.getUbicacion()).isEqualTo("Universidad");
        assertThat(e.getEnlaceAcceso()).isNull();
        assertThat(e.getOrganizador()).isEqualTo("Comunidad");
        assertThat(e.getResumen()).isEqualTo("Resumen");
        assertThat(e.getDescripcion()).isEqualTo("Descripcion");
        assertThat(e.getRequisitos()).isEqualTo("Requisitos");
        assertThat(e.getInscripcion()).isEqualTo("Inscripcion");
        assertThat(e.getCupos()).isEqualTo(40);
        assertThat(e.getPopularidad()).isZero();
        assertThat(e.isDestacado()).isFalse();
        assertThat(e.getPublicadoEn()).isEqualTo(LocalDateTime.of(2026, 12, 1, 8, 0));
        assertThat(e.getFotos()).isEmpty();
        assertThat(e.getId()).isNull();
    }

    @Test
    void esAutorComparaPorId() {
        Usuario autor = usuario(1);
        Evento e = evento(autor);
        assertThat(e.getAutor()).isSameAs(autor);
        assertThat(e.esAutor(usuario(1))).isTrue();
        assertThat(e.esAutor(usuario(2))).isFalse();
        assertThat(e.esAutor(null)).isFalse();
        // Los eventos cargados por el equipo no tienen autor
        assertThat(evento(null).esAutor(autor)).isFalse();
    }

    @Test
    void serviciosYExpositores() {
        Evento e = evento(null);
        assertThat(e.isEstacionamiento()).isFalse();
        assertThat(e.getExpositores()).isNull();
        assertThat(e.listaExpositores()).isEmpty();

        e.definirServicios(true, false, true, false, "Estudio Pudú\n\n  Club Retro  \n");

        assertThat(e.isEstacionamiento()).isTrue();
        assertThat(e.isLocomocion()).isFalse();
        assertThat(e.isComida()).isTrue();
        assertThat(e.isAlojamiento()).isFalse();
        assertThat(e.getExpositores()).startsWith("Estudio");
        assertThat(e.listaExpositores()).containsExactly("Estudio Pudú", "Club Retro");

        e.definirServicios(false, true, false, true, "   ");
        assertThat(e.isLocomocion()).isTrue();
        assertThat(e.isAlojamiento()).isTrue();
        assertThat(e.listaExpositores()).isEmpty();
    }
}
