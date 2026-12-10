package com.duoc.seguridadcalidad.controller;

import static com.duoc.seguridadcalidad.controller.ApoyoWeb.sesion;
import static com.duoc.seguridadcalidad.controller.ApoyoWeb.usuario;
import static org.hamcrest.Matchers.containsString;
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
import com.duoc.seguridadcalidad.backend.Dtos.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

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
        Usuario ana = new Usuario("ana", "ana@eventosgamer.cl", "Ana Rojas", "USER", "Street Fighter 6, Tekken 8");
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
                null));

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
}
