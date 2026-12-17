package com.duoc.seguridadcalidad.config;

import static com.duoc.seguridadcalidad.controller.ApoyoWeb.sesion;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.duoc.seguridadcalidad.backend.BackendClient;
import com.duoc.seguridadcalidad.backend.Dtos.LoginResponse;
import com.duoc.seguridadcalidad.backend.Dtos.Portada;
import com.duoc.seguridadcalidad.controller.ApoyoWeb;
import com.duoc.seguridadcalidad.controller.HomeController;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Cadena de filtros del sitio: rutas por rol, login contra la API, logout, CSRF y cabeceras de seguridad. */
@WebMvcTest(HomeController.class)
@Import(ApoyoWeb.class)
class WebSecurityConfigTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    BackendClient backend;

    static MockHttpServletRequest peticion(String contentType, long largo) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/eventos/2/medios");
        request.setContentType(contentType);
        request.setContent(new byte[(int) largo]);
        return request;
    }

    @Test
    void rutasAdminExigenElRolAdmin() throws Exception {
        mvc.perform(get("/admin/usuarios")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/admin/usuarios").with(sesion("diego", "USER"))).andExpect(status().isForbidden());
        // ADMIN pasa el filtro; en este contexto no hay controlador de /admin, asi que responde 404
        mvc.perform(get("/admin/usuarios").with(sesion("admin", "ADMIN"))).andExpect(status().isNotFound());
    }

    @Test
    void cualquierRutaNoPublicaPideLogin() throws Exception {
        mvc.perform(get("/una/ruta/nueva")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/una/ruta/nueva").with(sesion("ana", "USER"))).andExpect(status().isNotFound());
    }

    @Test
    void loginCorrectoLlevaAlInicioDeEventos() throws Exception {
        when(backend.login(eq("ana"), eq("Gamer2026!"), any())).thenReturn(Optional.of(
                new LoginResponse("jwt-ana", "Bearer", 1800, "ana", "Ana Rojas", "USER")));

        mvc.perform(formLogin("/login").user("ana").password("Gamer2026!"))
                .andExpect(authenticated().withUsername("ana").withRoles("USER"))
                .andExpect(redirectedUrl("/eventos"));
    }

    @Test
    void loginRechazadoVuelveAlFormularioConError() throws Exception {
        when(backend.login(anyString(), anyString(), any())).thenReturn(Optional.empty());

        mvc.perform(formLogin("/login").user("ana").password("incorrecta"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void logoutCierraLaSesionYBorraLaCookie() throws Exception {
        mvc.perform(post("/logout").with(csrf()).with(sesion("ana", "USER")))
                .andExpect(redirectedUrl("/login?logout"))
                .andExpect(cookie().maxAge("JSESSIONID", 0))
                .andExpect(unauthenticated());
    }

    @Test
    void formularioSinTokenCsrfRecibe403() throws Exception {
        mvc.perform(post("/eventos/1/comentarios").with(sesion("ana", "USER")).param("texto", "hola"))
                .andExpect(status().isForbidden());
    }

    @Test
    void subidaSinTokenCsrfQueSuperaElLimiteRecibe413() throws Exception {
        mvc.perform(post("/eventos/2/medios").with(sesion("ana", "USER"))
                        .contentType("multipart/form-data; boundary=limite")
                        .content(new byte[(int) WebSecurityConfig.MAXIMO_PETICION + 1]))
                .andExpect(status().isPayloadTooLarge());
    }

    @Test
    void respuestasIncluyenLaPoliticaDeContenidoCompleta() throws Exception {
        when(backend.portada()).thenReturn(new Portada(List.of(), List.of(), List.of(), List.of(), List.of(), List.of()));

        mvc.perform(get("/eventos").secure(true))
                .andExpect(header().string("Content-Security-Policy",
                        "default-src 'self'; img-src 'self' data:; style-src 'self'; script-src 'self'; "
                                + "form-action 'self'; frame-ancestors 'none'; base-uri 'self'; object-src 'none'"))
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"))
                .andExpect(header().string("Permissions-Policy", "camera=(), microphone=(), geolocation=(), payment=()"))
                .andExpect(header().string("Strict-Transport-Security", containsString("includeSubDomains")))
                .andExpect(header().string("X-Frame-Options", "DENY"));
    }

    @Test
    void subidaMultipartMayorAlLimiteSeReconoce() {
        assertThat(WebSecurityConfig.subidaDemasiadoGrande(peticion("multipart/form-data; boundary=x",
                WebSecurityConfig.MAXIMO_PETICION + 1))).isTrue();
    }

    @Test
    void subidaJustoEnElLimiteNoSeConsideraGrande() {
        assertThat(WebSecurityConfig.subidaDemasiadoGrande(peticion("multipart/form-data; boundary=x",
                WebSecurityConfig.MAXIMO_PETICION))).isFalse();
    }

    @Test
    void peticionGrandeQueNoEsMultipartNoSeConsideraSubida() {
        assertThat(WebSecurityConfig.subidaDemasiadoGrande(peticion("application/x-www-form-urlencoded",
                WebSecurityConfig.MAXIMO_PETICION + 1))).isFalse();
        assertThat(WebSecurityConfig.subidaDemasiadoGrande(peticion(null, WebSecurityConfig.MAXIMO_PETICION + 1)))
                .isFalse();
    }
}
