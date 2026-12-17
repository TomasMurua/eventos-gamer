package com.duoc.seguridadcalidad.controller;

import static com.duoc.seguridadcalidad.controller.ApoyoWeb.sesion;
import static com.duoc.seguridadcalidad.controller.ApoyoWeb.usuario;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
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
import com.duoc.seguridadcalidad.backend.Dtos.Marca;
import com.duoc.seguridadcalidad.backend.Dtos.MarcaEvento;
import com.duoc.seguridadcalidad.backend.RechazoBackendException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Marcas de las cuentas de empresa (/empresa/marcas): solo rol EMPRESA. */
@WebMvcTest(EmpresaController.class)
@Import(ApoyoWeb.class)
class EmpresaControllerTest {

    static final LocalDateTime FERIA = LocalDateTime.of(2026, 12, 19, 11, 0);
    static final Marca NEON = new Marca(3L, "NeonByte", "Periféricos para ganar", "Periféricos", true, true, true,
            false, List.of(new MarcaEvento(6L, "Feria Retro", FERIA), new MarcaEvento(1L, "Fest pasado",
            LocalDateTime.of(2026, 11, 14, 10, 0))));

    @Autowired
    MockMvc mvc;

    @MockitoBean
    BackendClient backend;

    @BeforeEach
    void eventosProximos() {
        when(backend.buscar(anyMap())).thenReturn(List.of(new EventoResumen(6L, "Feria Retro", "Super Mario World",
                "Retro", "PRESENCIAL", "Chile", "La Serena", FERIA, "Resumen", 10, false, null)));
    }

    static RequestPostProcessor empresa() {
        return sesion("neonbyte", "EMPRESA");
    }

    static MockHttpServletRequestBuilder enviar(String ruta, String... eventos) {
        return post(ruta).with(empresa()).with(csrf())
                .param("marca", "NeonByte").param("mensaje", "Periféricos para ganar").param("rubro", "Periféricos")
                .param("activo", "true").param("_activo", "on").param("enInicio", "true").param("_enInicio", "on")
                .param("_enBusqueda", "on").param("_enEventos", "on").param("eventos", eventos);
    }

    @Test
    void listaLasMarcasDeLaEmpresa() throws Exception {
        when(backend.marcas("jwt-neonbyte")).thenReturn(List.of(NEON,
                new Marca(4L, "Pausada", "m", "r", false, false, false, false, List.of())));

        mvc.perform(get("/empresa/marcas").with(empresa()))
                .andExpect(status().isOk())
                .andExpect(view().name("empresa/marcas"))
                .andExpect(content().string(containsString("Inicio, Búsqueda")))
                .andExpect(content().string(containsString("Feria Retro")))
                .andExpect(content().string(containsString("Pausada")))
                .andExpect(content().string(containsString("Sin eventos")));
    }

    @Test
    void listaVacia() throws Exception {
        when(backend.marcas("jwt-neonbyte")).thenReturn(List.of());
        mvc.perform(get("/empresa/marcas").with(empresa()))
                .andExpect(content().string(containsString("Todavía no tienes marcas")));
    }

    @Test
    void personasYVisitantesNoEntran() throws Exception {
        mvc.perform(get("/empresa/marcas").with(usuario("ana"))).andExpect(status().isForbidden());
        mvc.perform(get("/empresa/marcas").with(sesion("admin", "ADMIN"))).andExpect(status().isForbidden());
        mvc.perform(get("/empresa/marcas")).andExpect(redirectedUrl("/login"));
        mvc.perform(post("/empresa/marcas/3/eliminar").with(usuario("ana")).with(csrf()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(backend);
    }

    @Test
    void formularioNuevoConLosProximosEventos() throws Exception {
        mvc.perform(get("/empresa/marcas/nueva").with(empresa()))
                .andExpect(status().isOk())
                .andExpect(view().name("empresa/marca-form"))
                .andExpect(model().attribute("opcionesEventos", hasSize(1)))
                .andExpect(content().string(containsString("Nueva marca")))
                .andExpect(content().string(containsString("Feria Retro")));
    }

    @Test
    void creaLaMarcaConSusEventos() throws Exception {
        mvc.perform(enviar("/empresa/marcas/nueva", "6"))
                .andExpect(redirectedUrl("/empresa/marcas"))
                .andExpect(flash().attribute("aviso", "Creaste la marca."));
        verify(backend).crearMarca(Map.of("marca", "NeonByte", "mensaje", "Periféricos para ganar", "rubro",
                "Periféricos", "activo", true, "enInicio", true, "enBusqueda", false, "enEventos", false,
                "eventos", List.of(6L)), "jwt-neonbyte");
    }

    @Test
    void marcaActivaSinSeccionNiEventoNoLlegaALaApi() throws Exception {
        mvc.perform(post("/empresa/marcas/nueva").with(empresa()).with(csrf())
                        .param("marca", "NeonByte").param("mensaje", "m").param("rubro", "r").param("activo", "true")
                        .param("_enInicio", "on").param("_enBusqueda", "on").param("_enEventos", "on"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasErrors("form"))
                .andExpect(content().string(containsString("Elige al menos una sección")));
        verify(backend, never()).crearMarca(anyMap(), any());
    }

    @Test
    void rechazoDeLaApiAlCrear() throws Exception {
        when(backend.crearMarca(anyMap(), any())).thenThrow(new RechazoBackendException(409,
                "Llegaste al máximo de 10 marcas por empresa", Map.of("marca", "muy larga", "otro", "x")));
        mvc.perform(enviar("/empresa/marcas/nueva"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("form", "marca", "api"))
                .andExpect(content().string(containsString("máximo de 10 marcas")));
    }

    @Test
    void editarMuestraLosEventosElegidosAunqueYaPasaron() throws Exception {
        when(backend.marca(3L, "jwt-neonbyte")).thenReturn(Optional.of(NEON));
        mvc.perform(get("/empresa/marcas/3/editar").with(empresa()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("opcionesEventos", hasSize(2)))
                .andExpect(content().string(containsString("Editar marca")))
                .andExpect(content().string(containsString("Fest pasado")))
                .andExpect(content().string(containsString("checked")));
    }

    @Test
    void marcaAjenaOInexistenteDa404() throws Exception {
        when(backend.marca(9L, "jwt-neonbyte")).thenReturn(Optional.empty());
        mvc.perform(get("/empresa/marcas/9/editar").with(empresa())).andExpect(status().isNotFound());
        mvc.perform(enviar("/empresa/marcas/9/editar")).andExpect(status().isNotFound());
        verify(backend, never()).actualizarMarca(any(), anyMap(), any());
    }

    @Test
    void guardaLosCambios() throws Exception {
        when(backend.marca(3L, "jwt-neonbyte")).thenReturn(Optional.of(NEON));
        mvc.perform(enviar("/empresa/marcas/3/editar", "6", "1"))
                .andExpect(redirectedUrl("/empresa/marcas"))
                .andExpect(flash().attribute("aviso", "Guardaste los cambios de la marca."));
        verify(backend).actualizarMarca(eq(3L), anyMap(), eq("jwt-neonbyte"));
    }

    @Test
    void erroresAlEditarVuelvenAlFormulario() throws Exception {
        when(backend.marca(3L, "jwt-neonbyte")).thenReturn(Optional.of(NEON));
        when(backend.actualizarMarca(eq(3L), anyMap(), any())).thenThrow(new RechazoBackendException(400,
                "El texto de la marca no cumple las normas del sitio", Map.of()));
        mvc.perform(enviar("/empresa/marcas/3/editar"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("no cumple las normas")));
        mvc.perform(post("/empresa/marcas/3/editar").with(empresa()).with(csrf()).param("marca", ""))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "marca", "mensaje", "rubro"));
    }

    @Test
    void eliminaLaMarca() throws Exception {
        mvc.perform(post("/empresa/marcas/3/eliminar").with(empresa()).with(csrf()))
                .andExpect(redirectedUrl("/empresa/marcas"))
                .andExpect(flash().attribute("aviso", "Eliminaste la marca."));
        verify(backend).eliminarMarca(3L, "jwt-neonbyte");
    }
}
