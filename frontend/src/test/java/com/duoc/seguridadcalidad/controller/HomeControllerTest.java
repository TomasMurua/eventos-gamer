package com.duoc.seguridadcalidad.controller;

import static com.duoc.seguridadcalidad.controller.ApoyoWeb.usuario;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.duoc.seguridadcalidad.backend.BackendClient;
import com.duoc.seguridadcalidad.backend.Dtos.Banner;
import com.duoc.seguridadcalidad.backend.Dtos.Compartido;
import com.duoc.seguridadcalidad.backend.Dtos.EventoResumen;
import com.duoc.seguridadcalidad.backend.Dtos.Portada;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Portada publica y pagina de login. */
@WebMvcTest(HomeController.class)
@Import(ApoyoWeb.class)
class HomeControllerTest {

    static final EventoResumen FEST = new EventoResumen(1L, "Santiago Gaming Fest 2026", "Varios", "Convención",
            "PRESENCIAL", "Chile", "Santiago", LocalDateTime.of(2026, 11, 14, 10, 0), "La convención gamer", 980, true,
            null);
    static final EventoResumen COPA = new EventoResumen(2L, "Copa Online", "Valorant", "Torneo", "ONLINE", "Chile",
            null, LocalDateTime.of(2026, 12, 5, 19, 0), "Torneo por equipos", 120, false, null);
    static final Banner BANNER = new Banner("NeonByte", "Periféricos para ganar", "Periféricos");

    @Autowired
    MockMvc mvc;

    @MockitoBean
    BackendClient backend;

    @ParameterizedTest
    @ValueSource(strings = {"/", "/home", "/recetas", "/eventos"})
    void portadaEsPublicaEnTodasSusRutas(String ruta) throws Exception {
        when(backend.portada()).thenReturn(new Portada(List.of(COPA), List.of(FEST), List.of(FEST), List.of(BANNER),
                List.of(), List.of()));

        mvc.perform(get(ruta))
                .andExpect(status().isOk())
                .andExpect(view().name("home"))
                .andExpect(model().attribute("recientes", contains(COPA)))
                .andExpect(model().attribute("populares", contains(FEST)))
                .andExpect(model().attribute("destacados", contains(FEST)))
                .andExpect(model().attribute("banners", contains(BANNER)))
                .andExpect(content().string(containsString("Santiago Gaming Fest 2026")))
                .andExpect(content().string(containsString("NeonByte")));
    }

    @Test
    void portadaMuestraElMuroDeLaComunidad() throws Exception {
        when(backend.portada()).thenReturn(new Portada(List.of(FEST), List.of(), List.of(), List.of(),
                List.of(new Compartido(1L, "Santiago Gaming Fest 2026", "diego", "¡Nos vemos ahí!",
                        LocalDateTime.of(2026, 11, 2, 18, 0))), List.of()));

        mvc.perform(get("/eventos"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("@diego")))
                .andExpect(content().string(containsString("¡Nos vemos ahí!")))
                .andExpect(content().string(containsString("2 de noviembre")));
    }

    @Test
    void portadaSinMuroUsaUnaListaVacia() throws Exception {
        when(backend.portada()).thenReturn(new Portada(List.of(), List.of(), List.of(), List.of(), null, List.of()));

        mvc.perform(get("/eventos"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("compartidos", empty()))
                .andExpect(content().string(containsString("Todavía no hay eventos publicados.")));
    }

    @Test
    void portadaConSesionOfrecePublicarEnVezDeIngresar() throws Exception {
        when(backend.portada()).thenReturn(new Portada(List.of(), List.of(), List.of(), List.of(), List.of(), List.of()));

        mvc.perform(get("/eventos").with(usuario("ana")))
                .andExpect(content().string(containsString("Publicar un evento")))
                .andExpect(content().string(not(containsString("Iniciar sesión"))));
    }

    @Test
    void loginMuestraElFormularioConTokenCsrf() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(content().string(containsString("name=\"username\"")))
                .andExpect(content().string(containsString("name=\"password\"")))
                .andExpect(content().string(containsString("name=\"_csrf\"")));
    }

    @Test
    void loginTrasExpirarLaSesionLoExplica() throws Exception {
        mvc.perform(get("/login").param("expirada", ""))
                .andExpect(content().string(containsString("Tu sesión expiró")));
    }

    @Test
    void portadaMuestraLosProximosEventos() throws Exception {
        when(backend.portada()).thenReturn(new Portada(List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(COPA)));
        mvc.perform(get("/eventos"))
                .andExpect(model().attribute("proximos", contains(COPA)))
                .andExpect(content().string(containsString("Próximos eventos")));

        when(backend.portada()).thenReturn(new Portada(List.of(), List.of(), List.of(), List.of(), List.of(), null));
        mvc.perform(get("/eventos"))
                .andExpect(model().attribute("proximos", empty()))
                .andExpect(content().string(not(containsString("Próximos eventos"))));
    }
}
