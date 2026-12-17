package com.duoc.seguridadcalidad.controller;

import static com.duoc.seguridadcalidad.controller.ApoyoWeb.sesion;
import static com.duoc.seguridadcalidad.controller.ApoyoWeb.usuario;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.never;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.duoc.seguridadcalidad.backend.BackendClient;
import com.duoc.seguridadcalidad.backend.Dtos.Aviso;
import com.duoc.seguridadcalidad.backend.Dtos.Usuario;
import com.duoc.seguridadcalidad.backend.RechazoBackendException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Pagina privada con los datos de la cuenta que inicio sesion. */
@WebMvcTest(PerfilController.class)
@Import(ApoyoWeb.class)
class PerfilControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    BackendClient backend;

    @Test
    void perfilMuestraLosDatosDelUsuarioDeLaSesion() throws Exception {
        Usuario ana = new Usuario("ana", "ana@eventosgamer.cl", "Ana Rojas", "USER", "Street Fighter 6, Tekken 8", "control", true, true);
        when(backend.yo("jwt-ana")).thenReturn(ana);

        mvc.perform(get("/perfil").with(usuario("ana")))
                .andExpect(status().isOk())
                .andExpect(view().name("perfil"))
                .andExpect(model().attribute("usuario", ana))
                .andExpect(content().string(containsString("Ana Rojas")))
                .andExpect(content().string(containsString("ana@eventosgamer.cl")))
                .andExpect(content().string(containsString("Street Fighter 6, Tekken 8")));
        verify(backend).yo("jwt-ana");
    }

    @Test
    void perfilDeUnAdministradorSinJuegosRegistrados() throws Exception {
        when(backend.yo("jwt-admin")).thenReturn(new Usuario("admin", "admin@eventosgamer.cl", "Admin", "ADMIN",
                null, "control", true, true));

        mvc.perform(get("/perfil").with(sesion("admin", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Administrador")))
                .andExpect(content().string(containsString("Sin juegos registrados")));
    }

    @Test
    void perfilSinSesionRedirigeAlLogin() throws Exception {
        mvc.perform(get("/perfil")).andExpect(redirectedUrl("/login"));
        verifyNoInteractions(backend);
    }

    @Test
    void perfilMuestraAvatarYAvisos() throws Exception {
        when(backend.yo("jwt-ana")).thenReturn(new Usuario("ana", "a@correo.cl", "Ana", "USER", "Celeste", "nave",
                true, false));
        when(backend.avisos("jwt-ana")).thenReturn(List.of(new Aviso("EVENTO", "Próximo evento de Celeste", 9L,
                "Speedrun Maratón Solidaria", LocalDateTime.of(2026, 12, 27, 12, 0))));

        mvc.perform(get("/perfil").with(usuario("ana")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/img/avatares/nave.svg")))
                .andExpect(content().string(containsString("Speedrun Maratón Solidaria")))
                .andExpect(content().string(containsString("Comentarios en mis eventos: desactivado")));
    }

    @Test
    void formularioDeEdicionConLosDatosActuales() throws Exception {
        when(backend.yo("jwt-ana")).thenReturn(new Usuario("ana", "a@correo.cl", "Ana", "USER", "Celeste", "nave",
                true, false));

        mvc.perform(get("/perfil/editar").with(usuario("ana")))
                .andExpect(status().isOk())
                .andExpect(view().name("perfil-editar"))
                .andExpect(content().string(containsString("value=\"Celeste\"")))
                .andExpect(content().string(containsString("name=\"_csrf\"")));
    }

    static MockHttpServletRequestBuilder guardar(String nombre, String avatar) {
        return post("/perfil/editar").with(usuario("ana")).with(csrf())
                .param("nombre", nombre).param("juegosInteres", "Celeste").param("avatar", avatar)
                .param("notifEventos", "true").param("_notifEventos", "on").param("_notifComentarios", "on");
    }

    @Test
    void guardarEnviaElPerfilYVuelveAlPerfil() throws Exception {
        mvc.perform(guardar("Ana María", "trofeo"))
                .andExpect(redirectedUrl("/perfil"))
                .andExpect(flash().attribute("aviso", "Guardaste los cambios de tu perfil."));
        verify(backend).actualizarPerfil(Map.of("nombre", "Ana María", "juegosInteres", "Celeste", "avatar", "trofeo",
                "notifEventos", true, "notifComentarios", false), "jwt-ana");
    }

    @Test
    void avatarFueraDeLaListaYDatosInvalidosNoLleganALaApi() throws Exception {
        mvc.perform(guardar("<script>", "../admin"))
                .andExpect(status().isOk())
                .andExpect(view().name("perfil-editar"))
                .andExpect(model().attributeHasFieldErrors("form", "nombre", "avatar"));
        verify(backend, never()).actualizarPerfil(anyMap(), any());
    }

    @Test
    void rechazoDeLaApiSeMuestraEnElFormulario() throws Exception {
        when(backend.actualizarPerfil(anyMap(), any())).thenThrow(new RechazoBackendException(400, "Datos inválidos",
                Map.of("nombre", "solo puede tener letras", "otro", "x")));

        mvc.perform(guardar("Ana", "control"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("form", "nombre", "api"))
                .andExpect(content().string(containsString("Datos inválidos")));
    }

    @Test
    void edicionSinSesionRedirigeAlLogin() throws Exception {
        mvc.perform(get("/perfil/editar")).andExpect(redirectedUrl("/login"));
        mvc.perform(post("/perfil/editar").with(csrf())).andExpect(redirectedUrl("/login"));
        verifyNoInteractions(backend);
    }
}
