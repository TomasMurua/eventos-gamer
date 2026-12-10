package com.duoc.seguridadcalidad.controller;

import static com.duoc.seguridadcalidad.controller.ApoyoWeb.usuario;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.duoc.seguridadcalidad.backend.BackendClient;
import com.duoc.seguridadcalidad.backend.Dtos.EventoResumen;
import com.duoc.seguridadcalidad.backend.Dtos.Filtros;
import com.duoc.seguridadcalidad.backend.RechazoBackendException;
import com.duoc.seguridadcalidad.controller.form.EventoForm;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Publicar un evento (/eventos/nuevo) y listar los eventos propios (/eventos/mios). */
@WebMvcTest(PublicacionController.class)
@Import(ApoyoWeb.class)
class PublicacionControllerTest {

    static final LocalDateTime FECHA = LocalDateTime.now().plusDays(10).withHour(18).withMinute(0).withSecond(0)
            .withNano(0);
    static final EventoResumen CREADO = new EventoResumen(11L, "Copa Quinta", "Tekken 8", "Torneo", "PRESENCIAL",
            "Chile", "Viña del Mar", FECHA, "Torneo abierto", 0, false, null);

    @Autowired
    MockMvc mvc;

    @MockitoBean
    BackendClient backend;

    @BeforeEach
    void categorias() {
        when(backend.filtros()).thenReturn(new Filtros(List.of(), List.of(), List.of(), List.of(),
                List.of("Convención", "Torneo")));
        when(backend.publicar(anyMap(), eq("jwt-ana"))).thenReturn(CREADO);
    }

    /** Evento con todos los campos obligatorios; cada prueba agrega o cambia lo que revisa. */
    static MockHttpServletRequestBuilder evento(String modalidad) {
        return evento(modalidad, FECHA.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")));
    }

    static MockHttpServletRequestBuilder evento(String modalidad, String fechaHora) {
        return post("/eventos/nuevo").with(csrf()).with(usuario("ana"))
                .param("nombre", "Copa Quinta").param("videojuego", "Tekken 8").param("categoria", "Torneo")
                .param("modalidad", modalidad).param("pais", "Chile").param("fechaHora", fechaHora)
                .param("organizador", "Club Tekken").param("resumen", "Torneo abierto")
                .param("descripcion", "Brackets dobles").param("requisitos", "Traer control")
                .param("inscripcion", "En el lugar");
    }

    @SuppressWarnings("unchecked")
    Map<String, Object> datosEnviados() {
        ArgumentCaptor<Map<String, Object>> captor = ArgumentCaptor.forClass(Map.class);
        verify(backend).publicar(captor.capture(), eq("jwt-ana"));
        return captor.getValue();
    }

    @Test
    void formularioParteComoEventoPresencialEnChile() throws Exception {
        mvc.perform(get("/eventos/nuevo").with(usuario("ana")))
                .andExpect(status().isOk())
                .andExpect(view().name("eventos/nuevo"))
                .andExpect(model().attribute("form", instanceOf(EventoForm.class)))
                .andExpect(model().attribute("form", hasProperty("modalidad", is("PRESENCIAL"))))
                .andExpect(model().attribute("form", hasProperty("pais", is("Chile"))))
                .andExpect(model().attribute("categorias", contains("Convención", "Torneo")));
    }

    @Test
    void publicarEventoPresencialEnviaLugarYDescartaElEnlace() throws Exception {
        mvc.perform(evento("PRESENCIAL").param("ciudad", "Viña del Mar").param("ubicacion", "Centro Cultural")
                        .param("enlaceAcceso", "https://no-aplica.example").param("cupos", "64"))
                .andExpect(redirectedUrl("/eventos/11"))
                .andExpect(flash().attribute("aviso", "Publicaste el evento. Ahora puedes agregarle fotos y videos."));

        assertThat(datosEnviados())
                .containsEntry("ciudad", "Viña del Mar")
                .containsEntry("ubicacion", "Centro Cultural")
                .containsEntry("enlaceAcceso", null)
                .containsEntry("cupos", 64)
                .containsEntry("fechaHora", FECHA.toString());
    }

    @Test
    void publicarEventoOnlineEnviaElEnlaceYDescartaElLugar() throws Exception {
        mvc.perform(evento("ONLINE").param("enlaceAcceso", "https://discord.gg/copa")
                        .param("ciudad", "Santiago").param("ubicacion", "Mi casa"))
                .andExpect(redirectedUrl("/eventos/11"));

        assertThat(datosEnviados())
                .containsEntry("modalidad", "ONLINE")
                .containsEntry("enlaceAcceso", "https://discord.gg/copa")
                .containsEntry("ciudad", null)
                .containsEntry("ubicacion", null);
    }

    @Test
    void eventoOnlineSinEnlaceNoSePublica() throws Exception {
        mvc.perform(evento("ONLINE"))
                .andExpect(status().isOk())
                .andExpect(view().name("eventos/nuevo"))
                .andExpect(model().attributeHasFieldErrorCode("form", "enlaceAcceso", "https"))
                .andExpect(model().attribute("categorias", contains("Convención", "Torneo")));
        verify(backend, never()).publicar(anyMap(), anyString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://inseguro.example", "javascript:alert(1)", "ftp://archivos.example"})
    void eventoOnlineConEnlaceQueNoEsHttpsNoSePublica(String enlace) throws Exception {
        mvc.perform(evento("ONLINE").param("enlaceAcceso", enlace))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("form", "enlaceAcceso", "https"))
                .andExpect(content().string(containsString("El enlace debe empezar con https://")));
        verify(backend, never()).publicar(anyMap(), anyString());
    }

    @Test
    void eventoPresencialSinCiudadNoSePublica() throws Exception {
        mvc.perform(evento("PRESENCIAL").param("ubicacion", "Centro Cultural"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("form", "ubicacion", "requerida"))
                .andExpect(content().string(containsString("Un evento presencial necesita ciudad y dirección")));
        verify(backend, never()).publicar(anyMap(), anyString());
    }

    @Test
    void eventoPresencialConDireccionEnBlancoNoSePublica() throws Exception {
        mvc.perform(evento("PRESENCIAL").param("ciudad", "Santiago").param("ubicacion", "   "))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("form", "ubicacion", "requerida"));
        verify(backend, never()).publicar(anyMap(), anyString());
    }

    @Test
    void formularioIncompletoMuestraCadaCampoObligatorio() throws Exception {
        mvc.perform(post("/eventos/nuevo").with(csrf()).with(usuario("ana")).param("modalidad", "ONLINE")
                        .param("enlaceAcceso", "https://discord.gg/copa").param("cupos", "0"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "nombre", "videojuego", "categoria", "fechaHora",
                        "organizador", "resumen", "descripcion", "requisitos", "inscripcion", "cupos"));
        verify(backend, never()).publicar(anyMap(), anyString());
    }

    @Test
    void fechaPasadaNoSePublica() throws Exception {
        mvc.perform(evento("ONLINE", "2020-01-01T10:00").param("enlaceAcceso", "https://discord.gg/copa"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("form", "fechaHora", "Future"));
        verify(backend, never()).publicar(anyMap(), anyString());
    }

    @Test
    void rechazoDeLaApiSeMuestraJuntoAlCampo() throws Exception {
        when(backend.publicar(anyMap(), eq("jwt-ana"))).thenThrow(new RechazoBackendException(400,
                "Hay datos inválidos", Map.of("categoria", "Categoría desconocida", "autor", "No se envía")));

        mvc.perform(evento("PRESENCIAL").param("ciudad", "Santiago").param("ubicacion", "Movistar Arena"))
                .andExpect(status().isOk())
                .andExpect(view().name("eventos/nuevo"))
                .andExpect(model().attributeHasFieldErrorCode("form", "categoria", "api"))
                .andExpect(model().errorCount(1))
                .andExpect(model().attribute("errorGeneral", "Hay datos inválidos"))
                .andExpect(content().string(containsString("Categoría desconocida")));
    }

    @Test
    void publicarRequiereTokenCsrf() throws Exception {
        mvc.perform(post("/eventos/nuevo").with(usuario("ana")).param("nombre", "Copa"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(backend);
    }

    @Test
    void publicarRequiereSesion() throws Exception {
        mvc.perform(get("/eventos/nuevo")).andExpect(redirectedUrl("/login"));
        verifyNoInteractions(backend);
    }

    @Test
    void misEventosListaLoPublicadoConElTokenPropio() throws Exception {
        when(backend.misEventos("jwt-ana")).thenReturn(List.of(CREADO));

        mvc.perform(get("/eventos/mios").with(usuario("ana")))
                .andExpect(status().isOk())
                .andExpect(view().name("eventos/mios"))
                .andExpect(model().attribute("eventos", contains(CREADO)))
                .andExpect(content().string(containsString("Publicaste 1 evento")));
    }

    @Test
    void misEventosSinPublicacionesMuestraLaListaVacia() throws Exception {
        when(backend.misEventos("jwt-diego")).thenReturn(List.of());

        mvc.perform(get("/eventos/mios").with(usuario("diego")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Publicaste 0 eventos")));
    }
}
