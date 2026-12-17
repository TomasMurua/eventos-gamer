package com.duoc.seguridadcalidad.controller;

import static com.duoc.seguridadcalidad.controller.ApoyoWeb.usuario;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasEntry;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.duoc.seguridadcalidad.backend.BackendClient;
import com.duoc.seguridadcalidad.backend.Dtos.Comunidad;
import com.duoc.seguridadcalidad.backend.Dtos.EventoDetalle;
import com.duoc.seguridadcalidad.backend.Dtos.EventoResumen;
import com.duoc.seguridadcalidad.backend.Dtos.Filtros;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Buscador publico de eventos (validacion de filtros) y detalle privado de un evento. */
@WebMvcTest(EventoController.class)
@Import(ApoyoWeb.class)
class EventoControllerTest {

    static final EventoResumen FEST = new EventoResumen(1L, "Santiago Gaming Fest 2026", "Varios", "Convención",
            "PRESENCIAL", "Chile", "Santiago", LocalDateTime.of(2026, 11, 14, 10, 0), "La convención gamer", 980, true,
            null);

    static final EventoDetalle DETALLE = new EventoDetalle(1L, "Copa {&url=https://otro.example}", "Tekken 8",
            "Torneo", "ONLINE", "Chile", null, LocalDateTime.of(2026, 12, 20, 18, 0), null, "https://start.gg/copa",
            "Club Tekken", "Brackets dobles", "Tener cuenta", "En start.gg", null, 40, List.of(), "ana", false,
            List.of(), new Comunidad(null, 0, null, List.of(), 0), null, List.of(), List.of(), List.of());

    static final Map<String, String> SIN_FILTROS = Map.of("nombre", "", "videojuego", "", "categoria", "",
            "lugar", "", "desde", "", "hasta", "", "modalidad", "");

    @Autowired
    MockMvc mvc;

    @MockitoBean
    BackendClient backend;

    @BeforeEach
    void datos() {
        when(backend.filtros()).thenReturn(new Filtros(List.of("Varios"), List.of("Convención"), List.of("Chile"),
                List.of("Santiago"), List.of("Torneo")));
        when(backend.buscar(anyMap())).thenReturn(List.of(FEST));
    }

    @Test
    void busquedaEsPublicaYEnviaLosFiltrosSinEspacios() throws Exception {
        mvc.perform(get("/eventos/buscar").param("nombre", "  copa  ").param("modalidad", "ONLINE")
                        .param("desde", "2026-11-01"))
                .andExpect(status().isOk())
                .andExpect(view().name("eventos/buscar"))
                .andExpect(model().attribute("errores", empty()))
                .andExpect(model().attribute("eventos", contains(FEST)))
                .andExpect(content().string(containsString("Santiago Gaming Fest 2026")));
        verify(backend).buscar(Map.of("nombre", "copa", "videojuego", "", "categoria", "", "lugar", "",
                "desde", "2026-11-01", "hasta", "", "modalidad", "ONLINE"));
    }

    @Test
    void parametrosDesconocidosNoLleganALaApi() throws Exception {
        mvc.perform(get("/eventos/buscar").param("autor", "ana").param("token", "jwt-robado"))
                .andExpect(status().isOk());
        verify(backend).buscar(SIN_FILTROS);
    }

    @ParameterizedTest
    @CsvSource({"nombre, 80", "videojuego, 80", "categoria, 40", "lugar, 60", "desde, 10", "hasta, 10",
        "modalidad, 10"})
    void filtroMasLargoQueSuLimiteResponde400SinConsultarLaApi(String filtro, int maximo) throws Exception {
        mvc.perform(get("/eventos/buscar").param(filtro, "a".repeat(maximo + 1)))
                .andExpect(status().isBadRequest())
                .andExpect(model().attribute("errores",
                        contains("El filtro " + filtro + " admite hasta " + maximo + " caracteres.")))
                .andExpect(model().attribute("eventos", empty()))
                .andExpect(model().attribute("filtros", hasEntry(filtro, "")));
        verify(backend, never()).buscar(anyMap());
    }

    @Test
    void filtroJustoEnElLimiteSeAcepta() throws Exception {
        mvc.perform(get("/eventos/buscar").param("nombre", "a".repeat(80)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("errores", empty()));
        verify(backend).buscar(any());
    }

    @ParameterizedTest
    @CsvSource({"desde, 2026-13-45", "hasta, mañana", "desde, %n%s%n%s"})
    void fechaQueNoExisteResponde400(String filtro, String valor) throws Exception {
        mvc.perform(get("/eventos/buscar").param(filtro, valor))
                .andExpect(status().isBadRequest())
                .andExpect(model().attribute("errores", contains("La fecha " + filtro + " no es válida.")))
                .andExpect(content().string(containsString("La fecha " + filtro + " no es válida.")));
        verify(backend, never()).buscar(anyMap());
    }

    @Test
    void modalidadFueraDeLaListaResponde400SinRepetirElValor() throws Exception {
        mvc.perform(get("/eventos/buscar").param("modalidad", "<b>X</b>"))
                .andExpect(status().isBadRequest())
                .andExpect(model().attribute("errores", contains("La modalidad debe ser presencial u online.")))
                .andExpect(model().attribute("filtros", hasEntry("modalidad", "")))
                .andExpect(content().string(not(containsString("<b>X</b>"))));
    }

    @Test
    void variosFiltrosInvalidosSeInformanJuntos() throws Exception {
        mvc.perform(get("/eventos/buscar").param("lugar", "x".repeat(61)).param("hasta", "31-12-2026")
                        .param("modalidad", "HIBRIDA"))
                .andExpect(status().isBadRequest())
                .andExpect(model().attribute("errores", hasSize(3)))
                .andExpect(model().attribute("errores", containsInAnyOrder("El filtro lugar admite hasta 60 caracteres.",
                        "La fecha hasta no es válida.", "La modalidad debe ser presencial u online.")));
    }

    @Test
    void detalleMuestraElEventoYEnlacesParaCompartirloCodificados() throws Exception {
        when(backend.detalle(1L, "jwt-diego")).thenReturn(Optional.of(DETALLE));

        mvc.perform(get("/eventos/1").with(usuario("diego")))
                .andExpect(status().isOk())
                .andExpect(view().name("eventos/detalle"))
                .andExpect(model().attribute("evento", DETALLE))
                .andExpect(model().attribute("enlaceEvento", "http://localhost/eventos/1"))
                .andExpect(model().attribute("redes", hasSize(5)))
                .andExpect(content().string(containsString("https://wa.me/?text=Copa%20%7B%26url%3Dhttps")))
                .andExpect(content().string(not(containsString("&url=https://otro.example"))));
    }

    @Test
    void eventoInexistenteResponde404() throws Exception {
        when(backend.detalle(eq(999L), any())).thenReturn(Optional.empty());

        mvc.perform(get("/eventos/999").with(usuario("diego"))).andExpect(status().isNotFound());
    }

    @Test
    void detalleRequiereSesion() throws Exception {
        mvc.perform(get("/eventos/1")).andExpect(redirectedUrl("/login"));
        verify(backend, never()).detalle(any(), any());
    }
}
