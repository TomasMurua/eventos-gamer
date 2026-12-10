package com.duoc.seguridadcalidad.controller;

import static com.duoc.seguridadcalidad.controller.ApoyoWeb.admin;
import static com.duoc.seguridadcalidad.controller.ApoyoWeb.usuario;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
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
import com.duoc.seguridadcalidad.backend.Dtos.UsuarioAdmin;
import com.duoc.seguridadcalidad.backend.RechazoBackendException;
import com.duoc.seguridadcalidad.controller.form.CambioClaveForm;
import com.duoc.seguridadcalidad.controller.form.UsuarioNuevoForm;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Panel de cuentas (/admin/usuarios): solo ADMIN, con validacion local y los rechazos de la API. */
@WebMvcTest(AdminUsuariosController.class)
@Import(ApoyoWeb.class)
class AdminUsuariosControllerTest {

    static final LocalDateTime CREADA = LocalDateTime.of(2026, 10, 1, 9, 30);
    static final UsuarioAdmin ANA = new UsuarioAdmin(5L, "ana", "ana@eventosgamer.cl", "Ana Rojas", "USER", true,
            CREADA, 3);
    static final UsuarioAdmin DIEGO_INACTIVO = new UsuarioAdmin(6L, "diego", "diego@eventosgamer.cl", "Diego Paz",
            "USER", false, CREADA, 1);

    @Autowired
    MockMvc mvc;

    @MockitoBean
    BackendClient backend;

    @BeforeEach
    void cuentas() {
        when(backend.usuario(5L, "jwt-admin")).thenReturn(ANA);
        when(backend.usuario(6L, "jwt-admin")).thenReturn(DIEGO_INACTIVO);
    }

    @Test
    void adminVeElListadoDeCuentasFiltrado() throws Exception {
        when(backend.usuarios("ana", "jwt-admin")).thenReturn(List.of(ANA));

        mvc.perform(get("/admin/usuarios").param("q", "ana").with(admin()))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/usuarios"))
                .andExpect(model().attribute("q", "ana"))
                .andExpect(model().attribute("usuarios", List.of(ANA)))
                .andExpect(content().string(containsString("@ana")))
                .andExpect(content().string(containsString("1 cuenta")));
    }

    @Test
    void elBotonDeEstadoEnviaElEstadoNuevoYLaVersionQueSeVe() throws Exception {
        when(backend.usuarios("", "jwt-admin")).thenReturn(List.of(ANA));

        mvc.perform(get("/admin/usuarios").with(admin()))
                .andExpect(content().string(containsString("name=\"activo\" value=\"false\"")))
                .andExpect(content().string(containsString("name=\"version\" value=\"3\"")));
    }

    @Test
    void busquedaMuyLargaSeRecortaA60Caracteres() throws Exception {
        when(backend.usuarios(anyString(), anyString())).thenReturn(List.of());

        mvc.perform(get("/admin/usuarios").param("q", "a".repeat(200)).with(admin()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("q", "a".repeat(60)));
        verify(backend).usuarios("a".repeat(60), "jwt-admin");
    }

    @Test
    void sinBusquedaSeListanTodasLasCuentas() throws Exception {
        when(backend.usuarios("", "jwt-admin")).thenReturn(List.of(ANA, DIEGO_INACTIVO));

        mvc.perform(get("/admin/usuarios").with(admin()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("2 cuentas")))
                .andExpect(content().string(containsString("Desactivada")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/admin/usuarios", "/admin/usuarios/nuevo", "/admin/usuarios/5"})
    void usuarioSinRolAdminRecibe403(String ruta) throws Exception {
        mvc.perform(get(ruta).with(usuario("diego"))).andExpect(status().isForbidden());
        verifyNoInteractions(backend);
    }

    @Test
    void usuarioSinRolAdminNoPuedeCambiarDatosAunqueEnvieElTokenCsrf() throws Exception {
        mvc.perform(post("/admin/usuarios/5/estado").with(csrf()).with(usuario("diego")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/usuarios/5/clave").with(csrf()).with(usuario("diego"))
                        .param("password", "NuevaClave2026").param("confirmacion", "NuevaClave2026"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(backend);
    }

    @Test
    void visitanteSinSesionEsEnviadoAlLogin() throws Exception {
        mvc.perform(get("/admin/usuarios")).andExpect(redirectedUrl("/login"));
        verifyNoInteractions(backend);
    }

    @Test
    void formularioNuevoPartePorElRolUsuario() throws Exception {
        mvc.perform(get("/admin/usuarios/nuevo").with(admin()))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/usuario-nuevo"))
                .andExpect(model().attribute("form", instanceOf(UsuarioNuevoForm.class)))
                .andExpect(model().attribute("form", hasProperty("rol", is("USER"))));
    }

    @Test
    void crearCuentaValidaEnviaLosDatosSinLaConfirmacionYAvisa() throws Exception {
        when(backend.crearUsuario(anyMap(), eq("jwt-admin"))).thenReturn(new UsuarioAdmin(9L, "camila",
                "camila@correo.cl", "Camila Soto", "ADMIN", true, CREADA, 0));

        mvc.perform(post("/admin/usuarios").with(csrf()).with(admin())
                        .param("nombre", "Camila Soto").param("username", "camila").param("email", "camila@correo.cl")
                        .param("rol", "ADMIN").param("password", "Torneos2026x").param("confirmacion", "Torneos2026x"))
                .andExpect(redirectedUrl("/admin/usuarios"))
                .andExpect(flash().attribute("aviso", "Se creó la cuenta @camila."));
        verify(backend).crearUsuario(Map.of("nombre", "Camila Soto", "username", "camila", "email",
                "camila@correo.cl", "password", "Torneos2026x", "rol", "ADMIN"), "jwt-admin");
    }

    @Test
    void crearConContrasenasDistintasNoLlamaALaApiNiDevuelveLaClave() throws Exception {
        mvc.perform(post("/admin/usuarios").with(csrf()).with(admin())
                        .param("nombre", "Camila Soto").param("username", "camila").param("email", "camila@correo.cl")
                        .param("rol", "USER").param("password", "ClaveSecreta123").param("confirmacion", "OtraClave123"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/usuario-nuevo"))
                .andExpect(model().attributeHasFieldErrorCode("form", "confirmacion", "distinta"))
                .andExpect(content().string(containsString("Las contraseñas no coinciden")))
                .andExpect(content().string(not(containsString("ClaveSecreta123"))))
                .andExpect(content().string(not(containsString("OtraClave123"))));
        verify(backend, never()).crearUsuario(anyMap(), anyString());
    }

    @Test
    void crearConDatosVaciosMuestraLosErroresDeValidacion() throws Exception {
        mvc.perform(post("/admin/usuarios").with(csrf()).with(admin()).param("rol", "SUPERADMIN"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "nombre", "username", "email", "password",
                        "confirmacion", "rol"));
        verify(backend, never()).crearUsuario(anyMap(), anyString());
    }

    @Test
    void crearRechazadoPorLaApiMarcaElCampoYMuestraElMensaje() throws Exception {
        when(backend.crearUsuario(anyMap(), anyString())).thenThrow(new RechazoBackendException(409,
                "El correo ya está registrado", Map.of("email", "Ya existe una cuenta con ese correo",
                "id", "Campo que el formulario no tiene")));

        mvc.perform(post("/admin/usuarios").with(csrf()).with(admin())
                        .param("nombre", "Ana Rojas").param("username", "ana2").param("email", "ana@eventosgamer.cl")
                        .param("rol", "USER").param("password", "Torneos2026x").param("confirmacion", "Torneos2026x"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/usuario-nuevo"))
                .andExpect(model().attributeHasFieldErrorCode("form", "email", "api"))
                .andExpect(model().errorCount(1))
                .andExpect(model().attribute("errorGeneral", "El correo ya está registrado"))
                .andExpect(model().attribute("form", hasProperty("password", nullValue())))
                .andExpect(content().string(containsString("Ya existe una cuenta con ese correo")))
                .andExpect(content().string(not(containsString("Torneos2026x"))));
    }

    @Test
    void editarMuestraLosDatosActualesDeLaCuenta() throws Exception {
        mvc.perform(get("/admin/usuarios/5").with(admin()))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/usuario-editar"))
                .andExpect(model().attribute("cuenta", ANA))
                .andExpect(model().attribute("form", hasProperty("email", is("ana@eventosgamer.cl"))))
                .andExpect(model().attribute("clave", instanceOf(CambioClaveForm.class)))
                .andExpect(content().string(containsString("@ana")))
                .andExpect(content().string(containsString("1 de octubre de 2026")))
                .andExpect(content().string(containsString("name=\"version\" value=\"3\"")));
    }

    @Test
    void actualizarGuardaLosCambiosYVuelveALaCuenta() throws Exception {
        when(backend.actualizarUsuario(eq(5L), anyMap(), eq("jwt-admin"))).thenReturn(ANA);

        mvc.perform(post("/admin/usuarios/5").with(csrf()).with(admin())
                        .param("nombre", "Ana María Rojas").param("email", "ana@eventosgamer.cl").param("rol", "ADMIN")
                        .param("activo", "true").param("version", "3"))
                .andExpect(redirectedUrl("/admin/usuarios/5"))
                .andExpect(flash().attribute("aviso", "Se guardaron los cambios de @ana."));
        verify(backend).actualizarUsuario(5L, Map.of("nombre", "Ana María Rojas", "email", "ana@eventosgamer.cl",
                "rol", "ADMIN", "activo", true, "version", 3L), "jwt-admin");
    }

    @Test
    void actualizarConDatosInvalidosVuelveAlFormularioSinLlamarALaApi() throws Exception {
        mvc.perform(post("/admin/usuarios/5").with(csrf()).with(admin())
                        .param("nombre", "<script>").param("email", "no-es-correo").param("rol", "ROOT"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/usuario-editar"))
                .andExpect(model().attributeHasFieldErrors("form", "nombre", "email", "rol"))
                .andExpect(model().attribute("cuenta", ANA))
                .andExpect(model().attribute("clave", instanceOf(CambioClaveForm.class)))
                .andExpect(content().string(not(containsString("<script>"))));
        verify(backend, never()).actualizarUsuario(anyLong(), anyMap(), anyString());
    }

    @Test
    void actualizarRechazadoPorLaApiMuestraElMotivo() throws Exception {
        when(backend.actualizarUsuario(eq(5L), anyMap(), anyString())).thenThrow(new RechazoBackendException(409,
                "Debe quedar al menos un administrador activo", Map.of("rol", "No puedes quitar este rol")));

        mvc.perform(post("/admin/usuarios/5").with(csrf()).with(admin())
                        .param("nombre", "Ana Rojas").param("email", "ana@eventosgamer.cl").param("rol", "USER")
                        .param("activo", "true"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/usuario-editar"))
                .andExpect(model().attributeHasFieldErrorCode("form", "rol", "api"))
                .andExpect(model().attribute("errorGeneral", "Debe quedar al menos un administrador activo"))
                .andExpect(content().string(containsString("Debe quedar al menos un administrador activo")));
    }

    @Test
    void formularioViejoMuestraElAvisoYLosDatosActuales() throws Exception {
        when(backend.actualizarUsuario(eq(5L), anyMap(), anyString())).thenThrow(new RechazoBackendException(409,
                "Otra persona cambió esta cuenta mientras la editabas. Revisa los datos actuales y vuelve a guardar.",
                null));

        mvc.perform(post("/admin/usuarios/5").with(csrf()).with(admin())
                        .param("nombre", "Ana Rojas").param("email", "ana@eventosgamer.cl").param("rol", "ADMIN")
                        .param("activo", "true").param("version", "2"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("cuenta", ANA))
                .andExpect(model().attribute("errorGeneral", containsString("Otra persona cambió esta cuenta")))
                // El formulario vuelve con los datos y la version actuales: un segundo clic no pisa el otro cambio
                .andExpect(model().attribute("form", hasProperty("rol", is("USER"))))
                .andExpect(model().attribute("form", hasProperty("version", is(3L))))
                .andExpect(content().string(containsString("name=\"version\" value=\"3\"")))
                .andExpect(content().string(containsString("<option value=\"USER\" selected=\"selected\">")));
    }

    @Test
    void unRechazoDeValidacionDeLaApiConservaLoEscritoYLaVersion() throws Exception {
        when(backend.actualizarUsuario(eq(5L), anyMap(), anyString())).thenThrow(new RechazoBackendException(400,
                "Revisa los datos", Map.of("email", "El correo no es válido")));

        mvc.perform(post("/admin/usuarios/5").with(csrf()).with(admin())
                        .param("nombre", "Ana Rojas").param("email", "ana@eventosgamer.cl").param("rol", "ADMIN")
                        .param("activo", "true").param("version", "2"))
                .andExpect(model().attributeHasFieldErrorCode("form", "email", "api"))
                .andExpect(model().attribute("form", hasProperty("rol", is("ADMIN"))))
                .andExpect(model().attribute("form", hasProperty("version", is(2L))));
    }

    @Test
    void unConflictoQueNoEsDeVersionConservaLoEscrito() throws Exception {
        when(backend.actualizarUsuario(eq(5L), anyMap(), anyString())).thenThrow(new RechazoBackendException(409,
                "El correo ya está registrado en otra cuenta", Map.of("email", "Ya está en uso")));

        mvc.perform(post("/admin/usuarios/5").with(csrf()).with(admin())
                        .param("nombre", "Ana Rojas").param("email", "otra@correo.cl").param("rol", "USER")
                        .param("activo", "true").param("version", "3"))
                .andExpect(model().attributeHasFieldErrorCode("form", "email", "api"))
                .andExpect(model().attribute("form", hasProperty("email", is("otra@correo.cl"))))
                .andExpect(model().attribute("form", hasProperty("version", is(3L))));
    }

    @Test
    void cambiarClaveAsignaLaContrasenaNuevaYAvisa() throws Exception {
        mvc.perform(post("/admin/usuarios/5/clave").with(csrf()).with(admin())
                        .param("password", "NuevaClave2026").param("confirmacion", "NuevaClave2026"))
                .andExpect(redirectedUrl("/admin/usuarios/5"))
                .andExpect(flash().attribute("aviso", containsString("Se asignó la contraseña nueva")));
        verify(backend).cambiarClave(5L, "NuevaClave2026", "jwt-admin");
    }

    @Test
    void cambiarClaveConConfirmacionDistintaNoLlamaALaApi() throws Exception {
        mvc.perform(post("/admin/usuarios/5/clave").with(csrf()).with(admin())
                        .param("password", "NuevaClave2026").param("confirmacion", "OtraClave2026"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/usuario-editar"))
                .andExpect(model().attributeHasFieldErrorCode("clave", "confirmacion", "distinta"))
                .andExpect(model().attribute("cuenta", ANA))
                .andExpect(model().attribute("form", hasProperty("nombre", is("Ana Rojas"))))
                .andExpect(content().string(not(containsString("NuevaClave2026"))));
        verify(backend, never()).cambiarClave(anyLong(), anyString(), anyString());
    }

    @Test
    void cambiarClaveVaciaMuestraLosCamposObligatorios() throws Exception {
        mvc.perform(post("/admin/usuarios/5/clave").with(csrf()).with(admin()))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("clave", "password", "confirmacion"))
                .andExpect(model().attributeHasFieldErrorCode("clave", "confirmacion", "NotBlank"));
        verify(backend, never()).cambiarClave(anyLong(), any(), anyString());
    }

    @Test
    void cambiarClaveRechazadaPorLaApiMarcaElCampoPassword() throws Exception {
        doThrow(new RechazoBackendException(400, "Hay datos inválidos",
                        Map.of("password", "Usa letras y números")))
                .when(backend).cambiarClave(eq(5L), anyString(), anyString());

        mvc.perform(post("/admin/usuarios/5/clave").with(csrf()).with(admin())
                        .param("password", "aaaaaaaaaaaa").param("confirmacion", "aaaaaaaaaaaa"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("clave", "password", "api"))
                .andExpect(model().attribute("errorClave", "Hay datos inválidos"))
                .andExpect(content().string(containsString("Usa letras y números")))
                .andExpect(content().string(not(containsString("aaaaaaaaaaaa"))));
    }

    @Test
    void cambiarClaveRechazadaSinErrorDeCampoSoloMuestraElMensaje() throws Exception {
        doThrow(new RechazoBackendException(429, "Demasiados cambios seguidos", null))
                .when(backend).cambiarClave(eq(5L), anyString(), anyString());

        mvc.perform(post("/admin/usuarios/5/clave").with(csrf()).with(admin())
                        .param("password", "NuevaClave2026").param("confirmacion", "NuevaClave2026"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasNoErrors("clave"))
                .andExpect(model().attribute("errorClave", "Demasiados cambios seguidos"));
    }

    @Test
    void desactivarUnaCuentaActivaConservaSusOtrosDatos() throws Exception {
        mvc.perform(post("/admin/usuarios/5/estado").param("activo", "false").param("version", "3")
                        .with(csrf()).with(admin()))
                .andExpect(redirectedUrl("/admin/usuarios"))
                .andExpect(flash().attribute("aviso", "Se desactivó la cuenta @ana."));
        verify(backend).actualizarUsuario(5L, Map.of("nombre", "Ana Rojas", "email", "ana@eventosgamer.cl",
                "rol", "USER", "activo", false, "version", 3L), "jwt-admin");
    }

    @Test
    void activarUnaCuentaInactiva() throws Exception {
        mvc.perform(post("/admin/usuarios/6/estado").param("activo", "true").param("version", "1")
                        .with(csrf()).with(admin()))
                .andExpect(redirectedUrl("/admin/usuarios"))
                .andExpect(flash().attribute("aviso", "Se activó la cuenta @diego."));
        verify(backend).actualizarUsuario(eq(6L), eq(Map.of("nombre", "Diego Paz", "email", "diego@eventosgamer.cl",
                "rol", "USER", "activo", true, "version", 1L)), eq("jwt-admin"));
    }

    @Test
    void unDobleClicNoDeshaceLaAccion() throws Exception {
        // ana ya esta activa y diego ya esta desactivado: el segundo envio no cambia nada
        mvc.perform(post("/admin/usuarios/5/estado").param("activo", "true").param("version", "3")
                        .with(csrf()).with(admin()))
                .andExpect(redirectedUrl("/admin/usuarios"))
                .andExpect(flash().attribute("aviso", "La cuenta @ana ya estaba activa."));
        mvc.perform(post("/admin/usuarios/6/estado").param("activo", "false").param("version", "1")
                        .with(csrf()).with(admin()))
                .andExpect(flash().attribute("aviso", "La cuenta @diego ya estaba desactivada."));
        verify(backend, never()).actualizarUsuario(anyLong(), anyMap(), anyString());
    }

    @Test
    void cambiarEstadoRechazadoPorLaApiMuestraElError() throws Exception {
        when(backend.actualizarUsuario(eq(5L), anyMap(), anyString())).thenThrow(new RechazoBackendException(409,
                "No puedes desactivar tu propia cuenta", null));

        mvc.perform(post("/admin/usuarios/5/estado").param("activo", "false").param("version", "3")
                        .with(csrf()).with(admin()))
                .andExpect(redirectedUrl("/admin/usuarios"))
                .andExpect(flash().attribute("error", "No puedes desactivar tu propia cuenta"))
                .andExpect(flash().attribute("aviso", nullValue()));
    }

    @Test
    void cambiarEstadoSinTokenCsrfEsRechazado() throws Exception {
        mvc.perform(post("/admin/usuarios/5/estado").with(admin())).andExpect(status().isForbidden());
        verifyNoInteractions(backend);
    }
}
