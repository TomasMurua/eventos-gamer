package com.duoc.seguridadcalidad.controller;

import static com.duoc.seguridadcalidad.controller.ApoyoWeb.usuario;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.duoc.seguridadcalidad.backend.BackendClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/**
 * Respuestas del sitio cuando la API falla. Se usa la pagina de perfil, que solo consulta /api/usuarios/me,
 * para provocar cada error desde el backend.
 */
@WebMvcTest(PerfilController.class)
@Import(ApoyoWeb.class)
class ErroresBackendAdviceTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    BackendClient backend;

    private final ErroresBackendAdvice advice = new ErroresBackendAdvice();

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void tokenRechazadoCierraLaSesionWebYPideLoginOtraVez() throws Exception {
        when(backend.yo("jwt-ana")).thenThrow(HttpClientErrorException.create(HttpStatus.UNAUTHORIZED, "401", null,
                null, null));
        MockHttpSession sesion = new MockHttpSession();

        mvc.perform(get("/perfil").session(sesion).with(usuario("ana")))
                .andExpect(redirectedUrl("/login?expirada"));

        assertThat(sesion.isInvalid()).isTrue();
    }

    @Test
    void tokenRechazadoSinSesionAbiertaSoloLimpiaLaAutenticacion() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("ana", null, "ROLE_USER"));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/perfil");

        String vista = advice.tokenRechazado(request);

        assertThat(vista).isEqualTo("redirect:/login?expirada");
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(request.getSession(false)).isNull();
    }

    @ParameterizedTest
    @CsvSource({
        "400, La solicitud no es válida",
        "403, No tienes acceso a esta página",
        "404, Esta página no existe"
    })
    void errorDelClienteSeMuestraConSuCodigo(int codigo, String titulo) throws Exception {
        when(backend.yo("jwt-ana")).thenThrow(HttpClientErrorException.create(HttpStatus.valueOf(codigo),
                "detalle interno", null, null, null));

        mvc.perform(get("/perfil").with(usuario("ana")))
                .andExpect(status().is(codigo))
                .andExpect(view().name("error"))
                .andExpect(model().attribute("status", codigo))
                .andExpect(content().string(containsString(titulo)))
                .andExpect(content().string(not(containsString("detalle interno"))));
    }

    @Test
    void backendCaidoResponde503SinMostrarDetallesInternos() throws Exception {
        when(backend.yo("jwt-ana")).thenThrow(new ResourceAccessException(
                "I/O error on GET request for \"http://backend:8081/api/usuarios/me\": Connection refused"));

        mvc.perform(get("/perfil").with(usuario("ana")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(view().name("error"))
                .andExpect(model().attribute("status", 503))
                .andExpect(content().string(containsString("Algo falló al cargar la página")))
                .andExpect(content().string(not(containsString("backend:8081"))))
                .andExpect(content().string(not(containsString("Connection refused"))));
    }

    @Test
    void errorInternoDelBackendTambienSeMuestraComo503() throws Exception {
        when(backend.yo("jwt-ana")).thenThrow(HttpServerErrorException.create(HttpStatus.INTERNAL_SERVER_ERROR,
                "500", null, "java.lang.NullPointerException at ...".getBytes(), null));

        mvc.perform(get("/perfil").with(usuario("ana")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().string(not(containsString("NullPointerException"))));
    }

    @Test
    void archivoMasGrandeQueElLimiteResponde413() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        ExtendedModelMap model = new ExtendedModelMap();

        String vista = advice.archivoGrande(response, model);

        assertThat(vista).isEqualTo("error");
        assertThat(response.getStatus()).isEqualTo(413);
        assertThat(model.getAttribute("status")).isEqualTo(413);
    }

    @Test
    void archivoGrandeSeTraduceAntesQueOtrosErrores() throws Exception {
        when(backend.yo("jwt-ana")).thenThrow(new MaxUploadSizeExceededException(8L * 1024 * 1024));

        mvc.perform(get("/perfil").with(usuario("ana")))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(content().string(containsString("El archivo es demasiado grande")));
    }
}
