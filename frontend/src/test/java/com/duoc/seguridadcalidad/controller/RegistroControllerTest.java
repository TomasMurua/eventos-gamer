package com.duoc.seguridadcalidad.controller;

import static com.duoc.seguridadcalidad.controller.ApoyoWeb.usuario;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.duoc.seguridadcalidad.backend.BackendClient;
import com.duoc.seguridadcalidad.backend.Dtos.RegistroResponse;
import com.duoc.seguridadcalidad.backend.RechazoBackendException;
import com.duoc.seguridadcalidad.controller.form.RegistroForm;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Registro publico de cuentas (/registro). */
@WebMvcTest(RegistroController.class)
@Import(ApoyoWeb.class)
class RegistroControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    BackendClient backend;

    static MockHttpServletRequestBuilder registro(String password, String confirmacion) {
        return post("/registro").with(csrf())
                .with(peticion -> {
                    peticion.setRemoteAddr("203.0.113.7");
                    return peticion;
                })
                .param("nombre", "Camila Soto").param("username", "camila").param("email", "camila@correo.cl")
                .param("password", password).param("confirmacion", confirmacion);
    }

    @Test
    void visitanteVeElFormularioVacio() throws Exception {
        mvc.perform(get("/registro"))
                .andExpect(status().isOk())
                .andExpect(view().name("registro"))
                .andExpect(model().attribute("form", instanceOf(RegistroForm.class)))
                .andExpect(content().string(containsString("name=\"_csrf\"")));
    }

    @Test
    void usuarioConSesionNoVuelveARegistrarse() throws Exception {
        mvc.perform(get("/registro").with(usuario("ana"))).andExpect(redirectedUrl("/eventos"));
    }

    @Test
    void registroValidoEnviaLosDatosSinConfirmacionYConLaIpDelVisitante() throws Exception {
        when(backend.registrar(anyMap(), any())).thenReturn(new RegistroResponse("camila", "Camila Soto"));

        mvc.perform(registro("Torneos2026x", "Torneos2026x"))
                .andExpect(redirectedUrl("/login?registrado"));
        verify(backend).registrar(Map.of("nombre", "Camila Soto", "username", "camila", "email", "camila@correo.cl",
                "password", "Torneos2026x"), "203.0.113.7");
    }

    @Test
    void contrasenasDistintasNoLlegaALaApiNiSeDevuelven() throws Exception {
        mvc.perform(registro("ClaveSecreta123", "OtraClave123"))
                .andExpect(status().isOk())
                .andExpect(view().name("registro"))
                .andExpect(model().attributeHasFieldErrorCode("form", "confirmacion", "distinta"))
                .andExpect(model().attribute("form", hasProperty("password", nullValue())))
                .andExpect(model().attribute("form", hasProperty("confirmacion", nullValue())))
                .andExpect(content().string(not(containsString("ClaveSecreta123"))));
        verify(backend, never()).registrar(anyMap(), any());
    }

    @Test
    void formularioVacioMuestraLosCamposObligatorios() throws Exception {
        mvc.perform(post("/registro").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "nombre", "username", "email", "password",
                        "confirmacion"))
                .andExpect(content().string(containsString("Escribe tu nombre completo")));
        verifyNoInteractions(backend);
    }

    @Test
    void datosConFormatoInvalidoSeRechazanAntesDeLlamarALaApi() throws Exception {
        mvc.perform(post("/registro").with(csrf())
                        .param("nombre", "<script>alert(1)</script>").param("username", "ana rojas")
                        .param("email", "no-es-correo").param("password", "corta").param("confirmacion", "corta"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "nombre", "username", "email", "password"))
                .andExpect(content().string(not(containsString("<script>alert(1)</script>"))));
        verifyNoInteractions(backend);
    }

    @Test
    void usuarioRepetidoSeMarcaEnElCampoQueIndicaLaApi() throws Exception {
        when(backend.registrar(anyMap(), any())).thenThrow(new RechazoBackendException(409,
                "El nombre de usuario o el correo ya están registrados",
                Map.of("username", "Ese nombre de usuario ya existe", "rol", "No se puede elegir")));

        mvc.perform(registro("Torneos2026x", "Torneos2026x"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("form", "username", "api"))
                .andExpect(model().errorCount(1))
                .andExpect(model().attribute("errorGeneral", "El nombre de usuario o el correo ya están registrados"))
                .andExpect(content().string(containsString("Ese nombre de usuario ya existe")))
                .andExpect(content().string(not(containsString("Torneos2026x"))));
    }

    @Test
    void demasiadosRegistrosDesdeLaMismaRedMuestraElMensaje() throws Exception {
        when(backend.registrar(anyMap(), any())).thenThrow(new RechazoBackendException(429,
                "Se crearon demasiadas cuentas desde tu red. Intenta más tarde.", null));

        mvc.perform(registro("Torneos2026x", "Torneos2026x"))
                .andExpect(status().isOk())
                .andExpect(model().hasNoErrors())
                .andExpect(content().string(containsString("Se crearon demasiadas cuentas desde tu red")));
    }

    @Test
    void registroSinTokenCsrfEsRechazado() throws Exception {
        mvc.perform(post("/registro").param("nombre", "Camila")).andExpect(status().isForbidden());
        verifyNoInteractions(backend);
    }

    @Test
    void registroDeEmpresaUsaSuPropiaRutaDeLaApi() throws Exception {
        mvc.perform(get("/registro/empresa"))
                .andExpect(status().isOk())
                .andExpect(view().name("registro-empresa"))
                .andExpect(content().string(containsString("Nombre de la empresa")));
        mvc.perform(get("/registro/empresa").with(usuario("ana"))).andExpect(redirectedUrl("/eventos"));
        when(backend.registrarEmpresa(anyMap(), any())).thenReturn(new RegistroResponse("pixelco", "Pixel & Co."));

        mvc.perform(post("/registro/empresa").with(csrf()).with(peticion -> {
                            peticion.setRemoteAddr("203.0.113.8");
                            return peticion;
                        })
                        .param("nombre", "Pixel & Co.").param("username", "pixelco").param("email", "v@pixel.cl")
                        .param("password", "Marcas2026xy").param("confirmacion", "Marcas2026xy"))
                .andExpect(redirectedUrl("/login?registrado"));
        verify(backend).registrarEmpresa(Map.of("nombre", "Pixel & Co.", "username", "pixelco", "email",
                "v@pixel.cl", "password", "Marcas2026xy"), "203.0.113.8");
        verify(backend, never()).registrar(anyMap(), any());
    }

    @Test
    void registroDeEmpresaConErroresVuelveAlFormularioSinClaves() throws Exception {
        mvc.perform(post("/registro/empresa").with(csrf())
                        .param("nombre", "<b>x</b>").param("username", "pixelco").param("email", "v@pixel.cl")
                        .param("password", "Marcas2026xy").param("confirmacion", "Distinta2026"))
                .andExpect(status().isOk())
                .andExpect(view().name("registro-empresa"))
                .andExpect(model().attributeHasFieldErrors("form", "nombre", "confirmacion"))
                .andExpect(content().string(not(containsString("Marcas2026xy"))));
        verifyNoInteractions(backend);
    }
}
