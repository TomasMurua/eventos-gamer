package com.duoc.seguridadcalidad.controller.form;

import static com.duoc.seguridadcalidad.controller.form.Validacion.camposInvalidos;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EventoFormTest {

    static final LocalDateTime FECHA = LocalDateTime.now().plusDays(10).withSecond(0).withNano(0);

    static EventoForm valido() {
        EventoForm form = new EventoForm();
        form.setNombre("Copa Quinta");
        form.setVideojuego("Tekken 8");
        form.setCategoria("Torneo");
        form.setCiudad("Viña del Mar");
        form.setFechaHora(FECHA);
        form.setUbicacion("Centro Cultural");
        form.setEnlaceAcceso("https://discord.gg/copa");
        form.setOrganizador("Club Tekken");
        form.setResumen("Torneo abierto");
        form.setDescripcion("Brackets dobles");
        form.setRequisitos("Traer control");
        form.setInscripcion("En el lugar");
        form.setCupos(64);
        return form;
    }

    @Test
    void formularioNuevoEsPresencialEnChile() {
        EventoForm form = new EventoForm();

        assertThat(form.getModalidad()).isEqualTo("PRESENCIAL");
        assertThat(form.getPais()).isEqualTo("Chile");
        assertThat(form.online()).isFalse();
    }

    @Test
    void eventoPresencialEnviaElLugarYNoElEnlace() {
        Map<String, Object> datos = valido().paraApi();

        assertThat(datos).containsOnlyKeys("nombre", "videojuego", "categoria", "modalidad", "pais", "ciudad",
                "fechaHora", "ubicacion", "enlaceAcceso", "organizador", "resumen", "descripcion", "requisitos",
                "inscripcion", "cupos", "estacionamiento", "locomocion", "comida", "alojamiento", "expositores");
        assertThat(datos)
                .containsEntry("modalidad", "PRESENCIAL")
                .containsEntry("ciudad", "Viña del Mar")
                .containsEntry("ubicacion", "Centro Cultural")
                .containsEntry("enlaceAcceso", null)
                .containsEntry("fechaHora", FECHA.toString())
                .containsEntry("cupos", 64);
    }

    @Test
    void eventoOnlineEnviaElEnlaceYNoElLugar() {
        EventoForm form = valido();
        form.setModalidad("ONLINE");

        Map<String, Object> datos = form.paraApi();

        assertThat(form.online()).isTrue();
        assertThat(datos)
                .containsEntry("enlaceAcceso", "https://discord.gg/copa")
                .containsEntry("ciudad", null)
                .containsEntry("ubicacion", null);
    }

    @Test
    void sinFechaSeEnviaNullEnVezDeFallar() {
        EventoForm form = valido();
        form.setFechaHora(null);

        assertThat(form.paraApi()).containsEntry("fechaHora", null);
        assertThat(camposInvalidos(form)).containsExactly("fechaHora");
    }

    @Test
    void eventoCompletoEsValido() {
        EventoForm form = valido();

        assertThat(camposInvalidos(form)).isEmpty();
        assertThat(form.getNombre()).isEqualTo("Copa Quinta");
        assertThat(form.getVideojuego()).isEqualTo("Tekken 8");
        assertThat(form.getCategoria()).isEqualTo("Torneo");
        assertThat(form.getCiudad()).isEqualTo("Viña del Mar");
        assertThat(form.getFechaHora()).isEqualTo(FECHA);
        assertThat(form.getUbicacion()).isEqualTo("Centro Cultural");
        assertThat(form.getEnlaceAcceso()).isEqualTo("https://discord.gg/copa");
        assertThat(form.getOrganizador()).isEqualTo("Club Tekken");
        assertThat(form.getResumen()).isEqualTo("Torneo abierto");
        assertThat(form.getDescripcion()).isEqualTo("Brackets dobles");
        assertThat(form.getRequisitos()).isEqualTo("Traer control");
        assertThat(form.getInscripcion()).isEqualTo("En el lugar");
        assertThat(form.getCupos()).isEqualTo(64);
    }

    @Test
    void camposObligatoriosVaciosSonInvalidos() {
        EventoForm form = new EventoForm();
        form.setPais(" ");
        form.setModalidad("");

        assertThat(camposInvalidos(form)).containsExactlyInAnyOrder("nombre", "videojuego", "categoria", "modalidad",
                "pais", "fechaHora", "organizador", "resumen", "descripcion", "requisitos", "inscripcion");
    }

    @Test
    void modalidadSoloPuedeSerPresencialUOnline() {
        EventoForm form = valido();
        form.setModalidad("HIBRIDO");

        assertThat(camposInvalidos(form)).containsExactly("modalidad");
        assertThat(form.online()).isFalse();
    }

    @Test
    void fechaPasadaEsInvalida() {
        EventoForm form = valido();
        form.setFechaHora(LocalDateTime.now().minusDays(1));

        assertThat(camposInvalidos(form)).containsExactly("fechaHora");
    }

    @Test
    void cuposVanDe1A100000YSonOpcionales() {
        EventoForm form = valido();
        form.setCupos(0);
        assertThat(camposInvalidos(form)).containsExactly("cupos");
        form.setCupos(100_001);
        assertThat(camposInvalidos(form)).containsExactly("cupos");
        form.setCupos(100_000);
        assertThat(camposInvalidos(form)).isEmpty();
        form.setCupos(null);
        assertThat(camposInvalidos(form)).isEmpty();
    }

    @Test
    void textosMasLargosQueElLimiteSonInvalidos() {
        EventoForm form = valido();
        form.setNombre("a".repeat(121));
        form.setCiudad("a".repeat(61));
        form.setUbicacion("a".repeat(201));
        form.setEnlaceAcceso("https://" + "a".repeat(200));
        form.setResumen("a".repeat(256));
        form.setDescripcion("a".repeat(4001));

        assertThat(camposInvalidos(form)).containsExactlyInAnyOrder("nombre", "ciudad", "ubicacion", "enlaceAcceso",
                "resumen", "descripcion");
    }

    @Test
    void enviaLosServiciosYLosExpositores() {
        EventoForm form = valido();
        form.setEstacionamiento(true);
        form.setLocomocion(true);
        form.setComida(false);
        form.setAlojamiento(true);
        form.setExpositores("Estudio Pudú\nClub Retro");
        assertThat(form.isEstacionamiento()).isTrue();
        assertThat(form.isLocomocion()).isTrue();
        assertThat(form.isComida()).isFalse();
        assertThat(form.isAlojamiento()).isTrue();
        assertThat(form.getExpositores()).contains("Club Retro");
        assertThat(form.paraApi()).containsEntry("estacionamiento", true).containsEntry("comida", false)
                .containsEntry("alojamiento", true).containsEntry("expositores", "Estudio Pudú\nClub Retro");
        form.setExpositores("x".repeat(501));
        assertThat(Validacion.camposInvalidos(form)).contains("expositores");
    }
}
