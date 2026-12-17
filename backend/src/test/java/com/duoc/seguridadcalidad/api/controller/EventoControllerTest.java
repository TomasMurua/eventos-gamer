package com.duoc.seguridadcalidad.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.api.dto.BannerDto;
import com.duoc.seguridadcalidad.api.model.SeccionSitio;
import java.util.List;
import com.duoc.seguridadcalidad.api.dto.ComentarioRequest;
import com.duoc.seguridadcalidad.api.dto.CompartirRequest;
import com.duoc.seguridadcalidad.api.dto.DenunciaRequest;
import com.duoc.seguridadcalidad.api.dto.DenunciaRespuesta;
import com.duoc.seguridadcalidad.api.dto.EventoDetalle;
import com.duoc.seguridadcalidad.api.dto.NuevoEventoRequest;
import com.duoc.seguridadcalidad.api.dto.ValoracionRequest;
import com.duoc.seguridadcalidad.api.error.ConflictoException;
import com.duoc.seguridadcalidad.api.model.Evento;
import com.duoc.seguridadcalidad.api.model.MedioEvento;
import com.duoc.seguridadcalidad.api.model.Modalidad;
import com.duoc.seguridadcalidad.api.model.MotivoDenuncia;
import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.service.ComunidadService;
import com.duoc.seguridadcalidad.api.service.EventoService;
import com.duoc.seguridadcalidad.api.service.MedioService;
import com.duoc.seguridadcalidad.api.service.MedioService.ArchivoMedio;
import com.duoc.seguridadcalidad.api.service.ModeracionService;
import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class EventoControllerTest {

    @Mock
    EventoService eventos;

    @Mock
    MedioService medios;

    @Mock
    ComunidadService comunidad;

    @Mock
    ModeracionService moderacion;

    EventoController controller;
    final Principal ana = () -> "ana";

    @BeforeEach
    void preparar() {
        controller = new EventoController(eventos, medios, comunidad, moderacion);
    }

    @Test
    void valoracionesSimultaneasSeReintentanUnaVez() {
        doThrow(new DataIntegrityViolationException("uk_valoracion")).doNothing()
                .when(comunidad).valorar(3L, "ana", 4);
        controller.valorar(3L, new ValoracionRequest(4), ana);
        verify(comunidad, times(2)).valorar(3L, "ana", 4);
    }

    @Test
    void denunciaDuplicadaSimultaneaRespondeConflicto() {
        when(moderacion.denunciar(3L, 9L, "ana", MotivoDenuncia.SPAM))
                .thenReturn(new DenunciaRespuesta(false))
                .thenThrow(new DataIntegrityViolationException("uk_denuncia"));
        assertThat(controller.denunciar(3L, 9L, new DenunciaRequest(MotivoDenuncia.SPAM), ana).comentarioOculto())
                .isFalse();
        assertThatThrownBy(() -> controller.denunciar(3L, 9L, new DenunciaRequest(MotivoDenuncia.SPAM), ana))
                .isInstanceOf(ConflictoException.class).hasMessage("Ya denunciaste este comentario");
    }

    @Test
    void detalleInexistenteDa404() {
        when(eventos.detalle(99L, "ana")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> controller.detalle(99L, ana)).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void medioSeEntregaInlineYSinCache() {
        when(medios.leer(2L, 7L)).thenReturn(new ArchivoMedio(new ByteArrayResource(new byte[] {1, 2}), "image/png",
                "medio-7.png"));
        ResponseEntity<?> r = controller.medio(2L, 7L);
        assertThat(r.getHeaders().getContentType()).hasToString("image/png");
        assertThat(r.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION)).isEqualTo("inline; filename=\"medio-7.png\"");
        assertThat(r.getHeaders().getCacheControl()).isEqualTo("no-store");
    }

    @Test
    void subirMedioDevuelveSoloIdTipoYDescripcion() {
        MockMultipartFile archivo = new MockMultipartFile("archivo", new byte[] {1});
        MedioEvento m = new MedioEvento(mock(Evento.class), mock(Usuario.class), MedioEvento.Tipo.VIDEO, "x.mp4",
                "video/mp4", 1, "Trailer", LocalDateTime.now());
        when(medios.subir(2L, "ana", archivo, "Trailer")).thenReturn(m);
        EventoDetalle.Medio dto = controller.subirMedio(2L, archivo, "Trailer", ana);
        assertThat(dto.tipo()).isEqualTo("VIDEO");
        assertThat(dto.descripcion()).isEqualTo("Trailer");
    }

    @Test
    void delegaEnLosServiciosConElUsuarioDelToken() {
        controller.portada();
        controller.filtros();
        controller.buscar("a", "b", "c", "d", LocalDate.of(2026, 1, 1), null, Modalidad.ONLINE);
        controller.mios(ana);
        NuevoEventoRequest req = mock(NuevoEventoRequest.class);
        controller.publicar(req, ana);
        controller.comentar(1L, new ComentarioRequest("Hola"), ana);
        controller.eliminarComentario(1L, 2L, ana);
        controller.eliminarMedio(1L, 3L, ana);
        controller.compartir(1L, new CompartirRequest("Vamos"), ana);

        verify(eventos).buscar("a", "b", "c", "d", LocalDate.of(2026, 1, 1), null, Modalidad.ONLINE);
        verify(eventos).publicadosPor("ana");
        verify(eventos).publicar(req, "ana");
        verify(comunidad).comentar(1L, "ana", "Hola");
        verify(comunidad).eliminarComentario(1L, 2L, "ana");
        verify(medios).eliminar(1L, 3L, "ana");
        verify(comunidad).compartir(1L, "ana", "Vamos");
        verify(eventos).portada();
        verify(eventos).filtros();
    }

    @Test
    void publicidadPorSeccion() {
        var aviso = new BannerDto("NeonByte", "Periféricos", "Tecnología");
        when(eventos.publicidad(SeccionSitio.BUSQUEDA)).thenReturn(List.of(aviso));
        assertThat(controller.publicidad(SeccionSitio.BUSQUEDA))
                .containsExactly(aviso);
    }
}
