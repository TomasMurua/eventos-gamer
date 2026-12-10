package com.duoc.seguridadcalidad.controller;

import static com.duoc.seguridadcalidad.controller.ApoyoWeb.usuario;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.duoc.seguridadcalidad.backend.BackendClient;
import com.duoc.seguridadcalidad.backend.Dtos.Comentario;
import com.duoc.seguridadcalidad.backend.Dtos.DenunciaRespuesta;
import com.duoc.seguridadcalidad.backend.RechazoBackendException;
import jakarta.servlet.http.HttpServletResponse;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.HttpClientErrorException;

/** Fotos y videos, comentarios, denuncias, valoraciones y compartir en el detalle de un evento. */
@WebMvcTest(ComunidadController.class)
@Import(ApoyoWeb.class)
class ComunidadControllerTest {

    static final MockMultipartFile FOTO = new MockMultipartFile("archivo", "afiche.png", "image/png",
            new byte[] {(byte) 0x89, 'P', 'N', 'G'});

    @Autowired
    MockMvc mvc;

    @MockitoBean
    BackendClient backend;

    static Comentario comentario(String estado) {
        return new Comentario(8L, "ana", "¡Nos vemos!", LocalDateTime.of(2026, 11, 3, 21, 14), true, estado, false);
    }

    @Test
    void autorSubeUnaFotoConSuToken() throws Exception {
        mvc.perform(multipart("/eventos/2/medios").file(FOTO).param("descripcion", "Afiche")
                        .with(csrf()).with(usuario("ana")))
                .andExpect(redirectedUrl("/eventos/2#medios"))
                .andExpect(flash().attribute("aviso", "Se agregó el archivo al evento."));
        verify(backend).subirMedio(eq(2L), argThat(a -> "afiche.png".equals(a.getOriginalFilename())), eq("Afiche"),
                eq("jwt-ana"));
    }

    @Test
    void subirSinElegirArchivoNoLlamaALaApi() throws Exception {
        MockMultipartFile vacio = new MockMultipartFile("archivo", "", "application/octet-stream", new byte[0]);

        mvc.perform(multipart("/eventos/2/medios").file(vacio).with(csrf()).with(usuario("ana")))
                .andExpect(redirectedUrl("/eventos/2#medios"))
                .andExpect(flash().attribute("error", "Selecciona una foto o un video"));
        verifyNoInteractions(backend);
    }

    @Test
    void subidaRechazadaPorLaApiMuestraSuMensaje() throws Exception {
        when(backend.subirMedio(eq(2L), any(), anyString(), anyString())).thenThrow(new RechazoBackendException(400,
                "Solo se aceptan fotos JPG, PNG o WebP y videos MP4 o WebM", null));

        mvc.perform(multipart("/eventos/2/medios").file(FOTO).with(csrf()).with(usuario("diego")))
                .andExpect(redirectedUrl("/eventos/2#medios"))
                .andExpect(flash().attribute("error", "Solo se aceptan fotos JPG, PNG o WebP y videos MP4 o WebM"))
                .andExpect(flash().attribute("aviso", nullValue()));
    }

    @Test
    void medioSeTransmiteDesdeElBackendConElRangoPedido() throws Exception {
        doAnswer(invocacion -> {
            HttpServletResponse respuesta = invocacion.getArgument(4);
            respuesta.setStatus(206);
            respuesta.setContentType("video/mp4");
            respuesta.getOutputStream().write(new byte[] {0, 1});
            return null;
        }).when(backend).transmitirMedio(eq(2L), eq(5L), eq("jwt-diego"), eq("bytes=0-1"), any());

        mvc.perform(get("/eventos/2/medios/5").header(HttpHeaders.RANGE, "bytes=0-1").with(usuario("diego")))
                .andExpect(status().isPartialContent())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "video/mp4"))
                .andExpect(content().bytes(new byte[] {0, 1}));
    }

    @Test
    void medioSinRangoPideElArchivoCompleto() throws Exception {
        mvc.perform(get("/eventos/2/medios/5").with(usuario("diego"))).andExpect(status().isOk());
        verify(backend).transmitirMedio(eq(2L), eq(5L), eq("jwt-diego"), isNull(), any());
    }

    @Test
    void medioRequiereSesion() throws Exception {
        mvc.perform(get("/eventos/2/medios/5")).andExpect(redirectedUrl("/login"));
        verifyNoInteractions(backend);
    }

    @Test
    void eliminarMedioVuelveALaSeccionDeArchivos() throws Exception {
        mvc.perform(post("/eventos/2/medios/5/eliminar").with(csrf()).with(usuario("ana")))
                .andExpect(redirectedUrl("/eventos/2#medios"))
                .andExpect(flash().attribute("aviso", "Se eliminó el archivo."));
        verify(backend).eliminarMedio(2L, 5L, "jwt-ana");
    }

    @Test
    void comentarioPublicadoNoMuestraAvisoDeRevision() throws Exception {
        when(backend.comentar(1L, "¡Nos vemos!", "jwt-ana")).thenReturn(comentario("PUBLICADO"));

        mvc.perform(post("/eventos/1/comentarios").param("texto", "¡Nos vemos!").with(csrf()).with(usuario("ana")))
                .andExpect(redirectedUrl("/eventos/1#comentarios"))
                .andExpect(flash().attributeCount(0));
    }

    @Test
    void comentarioRetenidoPorElFiltroAvisaQueQuedoEnRevision() throws Exception {
        when(backend.comentar(1L, "¡Nos vemos!", "jwt-ana")).thenReturn(comentario("PENDIENTE"));

        mvc.perform(post("/eventos/1/comentarios").param("texto", "¡Nos vemos!").with(csrf()).with(usuario("ana")))
                .andExpect(redirectedUrl("/eventos/1#comentarios"))
                .andExpect(flash().attribute("aviso", containsString("quedó en revisión")));
    }

    @Test
    void comentarioSinRespuestaDeLaApiNoFalla() throws Exception {
        when(backend.comentar(anyLong(), anyString(), anyString())).thenReturn(null);

        mvc.perform(post("/eventos/1/comentarios").param("texto", "Hola").with(csrf()).with(usuario("ana")))
                .andExpect(redirectedUrl("/eventos/1#comentarios"))
                .andExpect(flash().attributeCount(0));
    }

    @Test
    void comentarioDeMilCaracteresSeAcepta() throws Exception {
        mvc.perform(post("/eventos/1/comentarios").param("texto", "a".repeat(1000)).with(csrf()).with(usuario("ana")))
                .andExpect(redirectedUrl("/eventos/1#comentarios"));
        verify(backend).comentar(1L, "a".repeat(1000), "jwt-ana");
    }

    @Test
    void comentarioEnBlancoSeRechazaSinLlamarALaApi() throws Exception {
        mvc.perform(post("/eventos/1/comentarios").param("texto", "   ").with(csrf()).with(usuario("ana")))
                .andExpect(redirectedUrl("/eventos/1#comentarios"))
                .andExpect(flash().attribute("error", "El comentario debe tener entre 1 y 1000 caracteres."));
        verifyNoInteractions(backend);
    }

    @Test
    void comentarioDeMasDeMilCaracteresSeRechazaSinLlamarALaApi() throws Exception {
        mvc.perform(post("/eventos/1/comentarios").param("texto", "a".repeat(1001)).with(csrf()).with(usuario("ana")))
                .andExpect(redirectedUrl("/eventos/1#comentarios"))
                .andExpect(flash().attribute("error", "El comentario debe tener entre 1 y 1000 caracteres."));
        verifyNoInteractions(backend);
    }

    @Test
    void comentarioRechazadoPorLaApiMuestraSuMensaje() throws Exception {
        when(backend.comentar(anyLong(), anyString(), anyString())).thenThrow(new RechazoBackendException(429,
                "Estás comentando muy seguido. Espera un momento.", null));

        mvc.perform(post("/eventos/1/comentarios").param("texto", "Hola").with(csrf()).with(usuario("ana")))
                .andExpect(flash().attribute("error", "Estás comentando muy seguido. Espera un momento."));
    }

    @Test
    void denunciaQueOcultaElComentarioLoInforma() throws Exception {
        when(backend.denunciar(1L, 7L, "OFENSIVO", "jwt-ana")).thenReturn(new DenunciaRespuesta(true));

        mvc.perform(post("/eventos/1/comentarios/7/denunciar").param("motivo", "OFENSIVO").with(csrf())
                        .with(usuario("ana")))
                .andExpect(redirectedUrl("/eventos/1#comentarios"))
                .andExpect(flash().attribute("aviso", containsString("quedó oculto")));
    }

    @Test
    void denunciaQueNoOcultaElComentarioQuedaParaRevision() throws Exception {
        when(backend.denunciar(1L, 7L, "SPAM", "jwt-ana")).thenReturn(new DenunciaRespuesta(false));

        mvc.perform(post("/eventos/1/comentarios/7/denunciar").param("motivo", "SPAM").with(csrf())
                        .with(usuario("ana")))
                .andExpect(flash().attribute("aviso", "Gracias por avisar. Un administrador revisará el comentario."));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "ofensivo", "ODIO", "OFENSIVO' OR '1'='1"})
    void denunciaConMotivoFueraDeLaListaNoLlegaALaApi(String motivo) throws Exception {
        mvc.perform(post("/eventos/1/comentarios/7/denunciar").param("motivo", motivo).with(csrf())
                        .with(usuario("ana")))
                .andExpect(redirectedUrl("/eventos/1#comentarios"))
                .andExpect(flash().attribute("error", "Elige el motivo de la denuncia."));
        verifyNoInteractions(backend);
    }

    @Test
    void denunciaRepetidaMuestraElMensajeDeLaApi() throws Exception {
        when(backend.denunciar(anyLong(), anyLong(), anyString(), anyString())).thenThrow(
                new RechazoBackendException(409, "Ya denunciaste este comentario", null));

        mvc.perform(post("/eventos/1/comentarios/7/denunciar").param("motivo", "OTRO").with(csrf())
                        .with(usuario("ana")))
                .andExpect(flash().attribute("error", "Ya denunciaste este comentario"));
    }

    @Test
    void denunciarUnComentarioQueYaNoEstaMuestraUnAviso() throws Exception {
        when(backend.denunciar(anyLong(), anyLong(), anyString(), anyString())).thenThrow(
                HttpClientErrorException.create(HttpStatus.NOT_FOUND, "Not Found", HttpHeaders.EMPTY, new byte[0], null));

        mvc.perform(post("/eventos/1/comentarios/7/denunciar").param("motivo", "SPAM").with(csrf())
                        .with(usuario("ana")))
                .andExpect(redirectedUrl("/eventos/1#comentarios"))
                .andExpect(flash().attribute("error", "Ese comentario ya no está disponible."));
    }

    @Test
    void eliminarUnComentarioQueYaNoSePuedeBorrarMuestraUnAviso() throws Exception {
        doThrow(HttpClientErrorException.create(HttpStatus.FORBIDDEN, "Forbidden", HttpHeaders.EMPTY, new byte[0], null))
                .when(backend).eliminarComentario(1L, 7L, "jwt-ana");
        doThrow(HttpClientErrorException.create(HttpStatus.NOT_FOUND, "Not Found", HttpHeaders.EMPTY, new byte[0], null))
                .when(backend).eliminarComentario(1L, 8L, "jwt-ana");

        mvc.perform(post("/eventos/1/comentarios/7/eliminar").with(csrf()).with(usuario("ana")))
                .andExpect(redirectedUrl("/eventos/1#comentarios"))
                .andExpect(flash().attribute("error", containsString("solo un administrador lo puede borrar")));
        mvc.perform(post("/eventos/1/comentarios/8/eliminar").with(csrf()).with(usuario("ana")))
                .andExpect(flash().attribute("error", "Ese comentario ya no está disponible."));
    }

    @Test
    void eliminarComentarioUsaElTokenDeLaSesion() throws Exception {
        mvc.perform(post("/eventos/1/comentarios/7/eliminar").with(csrf()).with(usuario("diego")))
                .andExpect(redirectedUrl("/eventos/1#comentarios"))
                .andExpect(flash().attribute("aviso", "Se eliminó el comentario."));
        verify(backend).eliminarComentario(1L, 7L, "jwt-diego");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 5})
    void valoracionDentroDelRangoSeGuarda(int puntaje) throws Exception {
        mvc.perform(post("/eventos/1/valoracion").param("puntaje", String.valueOf(puntaje)).with(csrf())
                        .with(usuario("ana")))
                .andExpect(redirectedUrl("/eventos/1#valoracion"))
                .andExpect(flash().attribute("aviso", "Guardamos tu valoración."));
        verify(backend).valorar(1L, puntaje, "jwt-ana");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 6, -3})
    void valoracionFueraDeRangoSeRechaza(int puntaje) throws Exception {
        mvc.perform(post("/eventos/1/valoracion").param("puntaje", String.valueOf(puntaje)).with(csrf())
                        .with(usuario("ana")))
                .andExpect(redirectedUrl("/eventos/1#valoracion"))
                .andExpect(flash().attribute("error", "La valoración va de 1 a 5 estrellas."));
        verify(backend, never()).valorar(anyLong(), anyInt(), anyString());
    }

    @Test
    void compartirConMensajeLoEnviaTalCual() throws Exception {
        mvc.perform(post("/eventos/1/compartir").param("mensaje", "Vamos").with(csrf()).with(usuario("ana")))
                .andExpect(redirectedUrl("/eventos/1#compartir"))
                .andExpect(flash().attribute("aviso", "Compartiste el evento en el muro de LJCS."));
        verify(backend).compartir(1L, "Vamos", "jwt-ana");
    }

    @Test
    void compartirSinMensajeEnviaNull() throws Exception {
        mvc.perform(post("/eventos/1/compartir").param("mensaje", "   ").with(csrf()).with(usuario("ana")))
                .andExpect(redirectedUrl("/eventos/1#compartir"));
        verify(backend).compartir(1L, null, "jwt-ana");
    }

    @Test
    void compartirConMensajeDeMasDe280CaracteresSeRechaza() throws Exception {
        mvc.perform(post("/eventos/1/compartir").param("mensaje", "a".repeat(281)).with(csrf()).with(usuario("ana")))
                .andExpect(flash().attribute("error", "El mensaje admite hasta 280 caracteres."));
        verifyNoInteractions(backend);
    }

    @Test
    void compartirRechazadoPorLaApiMuestraSuMensaje() throws Exception {
        doThrow(new RechazoBackendException(409, "Ya compartiste este evento", null))
                .when(backend).compartir(eq(1L), any(), anyString());

        mvc.perform(post("/eventos/1/compartir").with(csrf()).with(usuario("ana")))
                .andExpect(redirectedUrl("/eventos/1#compartir"))
                .andExpect(flash().attribute("error", "Ya compartiste este evento"));
    }

    @Test
    void accionesSinTokenCsrfSonRechazadas() throws Exception {
        mvc.perform(post("/eventos/1/comentarios").param("texto", "hola").with(usuario("ana")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/eventos/1/comentarios/7/eliminar").with(usuario("ana"))).andExpect(status().isForbidden());
        mvc.perform(post("/eventos/2/medios/5/eliminar").with(usuario("ana"))).andExpect(status().isForbidden());
        verifyNoInteractions(backend);
    }
}
