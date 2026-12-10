package com.duoc.seguridadcalidad.controller;

import static com.duoc.seguridadcalidad.controller.ApoyoWeb.admin;
import static com.duoc.seguridadcalidad.controller.ApoyoWeb.usuario;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.doThrow;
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
import com.duoc.seguridadcalidad.backend.Dtos.ColaModeracion;
import com.duoc.seguridadcalidad.backend.Dtos.ComentarioModeracion;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.HttpClientErrorException;

/** Cola de moderacion de comentarios (/admin/comentarios): solo ADMIN y solo vistas conocidas. */
@WebMvcTest(ModeracionController.class)
@Import(ApoyoWeb.class)
class ModeracionControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    BackendClient backend;

    static ColaModeracion cola(String vista, ComentarioModeracion... comentarios) {
        return new ColaModeracion(vista, 2, 1, 0, List.of(comentarios));
    }

    static ComentarioModeracion denunciado() {
        Map<String, Long> denuncias = new LinkedHashMap<>();
        denuncias.put("OFENSIVO", 2L);
        denuncias.put("SPAM", 1L);
        return new ComentarioModeracion(7L, 1L, "Santiago Gaming Fest 2026", "diego", "<b>Texto denunciado</b>",
                LocalDateTime.of(2026, 11, 3, 21, 14), "PUBLICADO", null, denuncias, 3, null, null);
    }

    @Test
    void adminVeLaColaDePendientesPorDefecto() throws Exception {
        when(backend.moderacion("PENDIENTES", "jwt-admin")).thenReturn(cola("PENDIENTES"));

        mvc.perform(get("/admin/comentarios").with(admin()))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/comentarios"))
                .andExpect(model().attribute("vista", "PENDIENTES"))
                .andExpect(model().attribute("motivos", ModeracionController.MOTIVOS))
                .andExpect(content().string(containsString("No hay comentarios esperando revisión.")));
    }

    @Test
    void adminVeLosComentariosDenunciadosConSusMotivos() throws Exception {
        when(backend.moderacion("DENUNCIADOS", "jwt-admin")).thenReturn(cola("DENUNCIADOS", denunciado()));

        mvc.perform(get("/admin/comentarios").param("vista", "DENUNCIADOS").with(admin()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("vista", "DENUNCIADOS"))
                .andExpect(content().string(containsString("3 denuncias:")))
                .andExpect(content().string(containsString("Ofensivo (2)")))
                .andExpect(content().string(containsString("Spam (1)")))
                .andExpect(content().string(containsString("Mantener publicado")))
                .andExpect(content().string(containsString("&lt;b&gt;Texto denunciado&lt;/b&gt;")))
                .andExpect(content().string(not(containsString("<b>Texto denunciado</b>"))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"pendientes", "TODOS", "<script>alert(1)</script>", "PENDIENTES&vista=RECHAZADOS"})
    void vistaDesconocidaVuelveALaDePendientes(String vista) throws Exception {
        when(backend.moderacion("PENDIENTES", "jwt-admin")).thenReturn(cola("PENDIENTES"));

        mvc.perform(get("/admin/comentarios").param("vista", vista).with(admin()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("vista", "PENDIENTES"));
        verify(backend).moderacion("PENDIENTES", "jwt-admin");
    }

    @Test
    void aprobarVuelveALaMismaVista() throws Exception {
        mvc.perform(post("/admin/comentarios/7/aprobar").param("vista", "DENUNCIADOS").with(csrf()).with(admin()))
                .andExpect(redirectedUrl("/admin/comentarios?vista=DENUNCIADOS"))
                .andExpect(flash().attribute("aviso", "Comentario aprobado: ya se muestra en el evento."));
        verify(backend).moderar(7L, "aprobar", "jwt-admin");
    }

    @Test
    void rechazarSinVistaVuelveAPendientes() throws Exception {
        mvc.perform(post("/admin/comentarios/7/rechazar").with(csrf()).with(admin()))
                .andExpect(redirectedUrl("/admin/comentarios?vista=PENDIENTES"))
                .andExpect(flash().attribute("aviso", "Comentario rechazado: ya no se muestra en el evento."));
        verify(backend).moderar(7L, "rechazar", "jwt-admin");
    }

    @Test
    void eliminarConUnaVistaManipuladaNoArmaUnaRedireccionLibre() throws Exception {
        mvc.perform(post("/admin/comentarios/7/eliminar").param("vista", "x\r\nLocation: https://otro.example")
                        .with(csrf()).with(admin()))
                .andExpect(redirectedUrl("/admin/comentarios?vista=PENDIENTES"))
                .andExpect(flash().attribute("aviso", "Comentario eliminado."));
        verify(backend).eliminarComentarioModerado(7L, "jwt-admin");
    }

    @ParameterizedTest
    @ValueSource(strings = {"aprobar", "rechazar", "eliminar"})
    void comentarioQueOtroAdministradorYaResolvioMuestraUnAviso(String accion) throws Exception {
        HttpClientErrorException noEsta = HttpClientErrorException.create(HttpStatus.NOT_FOUND, "Not Found",
                HttpHeaders.EMPTY, new byte[0], null);
        doThrow(noEsta).when(backend).moderar(7L, accion, "jwt-admin");
        doThrow(noEsta).when(backend).eliminarComentarioModerado(7L, "jwt-admin");

        mvc.perform(post("/admin/comentarios/7/" + accion).param("vista", "DENUNCIADOS").with(csrf()).with(admin()))
                .andExpect(redirectedUrl("/admin/comentarios?vista=DENUNCIADOS"))
                .andExpect(flash().attribute("error", ModeracionController.YA_NO_ESTA))
                .andExpect(flash().attribute("aviso", nullValue()));
    }

    @Test
    void usuarioSinRolAdminRecibe403() throws Exception {
        mvc.perform(get("/admin/comentarios").with(usuario("diego"))).andExpect(status().isForbidden());
        mvc.perform(post("/admin/comentarios/7/aprobar").with(csrf()).with(usuario("diego")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/comentarios/7/eliminar").with(csrf()).with(usuario("diego")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(backend);
    }

    @Test
    void accionSinTokenCsrfEsRechazada() throws Exception {
        mvc.perform(post("/admin/comentarios/7/rechazar").with(admin())).andExpect(status().isForbidden());
        verifyNoInteractions(backend);
    }

    @Test
    void vistaValidaSoloAceptaLasTresVistasDeLaCola() {
        assertThat(ModeracionController.vistaValida("PENDIENTES")).isEqualTo("PENDIENTES");
        assertThat(ModeracionController.vistaValida("DENUNCIADOS")).isEqualTo("DENUNCIADOS");
        assertThat(ModeracionController.vistaValida("RECHAZADOS")).isEqualTo("RECHAZADOS");
        assertThat(ModeracionController.vistaValida("rechazados")).isEqualTo("PENDIENTES");
        assertThat(ModeracionController.vistaValida("")).isEqualTo("PENDIENTES");
    }

    @Test
    void cadaMotivoDeDenunciaTieneSuNombreCorto() {
        assertThat(ModeracionController.MOTIVOS).containsOnlyKeys(ComunidadController.MOTIVOS_DENUNCIA);
        assertThat(ModeracionController.MOTIVOS.values()).allSatisfy(nombre -> assertThat(nombre).isNotBlank());
    }
}
