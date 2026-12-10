package com.duoc.seguridadcalidad.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.api.error.DemasiadasSolicitudesException;
import com.duoc.seguridadcalidad.api.error.SolicitudInvalidaException;
import com.duoc.seguridadcalidad.api.model.Evento;
import com.duoc.seguridadcalidad.api.model.MedioEvento;
import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.repository.EventoRepository;
import com.duoc.seguridadcalidad.api.repository.MedioEventoRepository;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;
import com.duoc.seguridadcalidad.api.service.MedioService.ArchivoMedio;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class MedioServiceTest {

    static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
    static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0, 0, 0, 0, 0, 0, 0, 0, 0};
    static final String NOMBRE = "0f8fad5b-d9cb-469f-a165-70867728950e.png";

    @Mock
    EventoRepository eventos;

    @Mock
    UsuarioRepository usuarios;

    @Mock
    MedioEventoRepository medios;

    @TempDir
    Path directorio;

    MedioService service;
    Usuario ana;
    Usuario diego;
    Evento evento;

    @BeforeEach
    void preparar() throws IOException {
        // Limites pequenos: foto de 20 bytes, video de 30 y 100 bytes por usuario
        service = new MedioService(eventos, usuarios, medios, directorio.toString(), 20, 30, 100);
        ana = new Usuario("ana", "ana@correo.cl", "Ana", "hash", "USER");
        ReflectionTestUtils.setField(ana, "id", 1L);
        diego = new Usuario("diego", "diego@correo.cl", "Diego", "hash", "USER");
        ReflectionTestUtils.setField(diego, "id", 2L);
        evento = new Evento("Evento", "Tetris", "Retro", null, "Chile", "Talca", LocalDateTime.now(), "Calle", null,
                "Club", "R", "D", "Q", "I", 10, ana, LocalDateTime.now());
        ReflectionTestUtils.setField(evento, "id", 5L);
    }

    @AfterEach
    void limpiar() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    void autorPuedeSubir() {
        when(eventos.findById(5L)).thenReturn(Optional.of(evento));
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
    }

    MedioEvento medio(String archivo, String contentType) {
        MedioEvento m = new MedioEvento(evento, ana, MedioEvento.Tipo.FOTO, archivo, contentType, 12, "Afiche",
                LocalDateTime.now());
        ReflectionTestUtils.setField(m, "id", 7L);
        return m;
    }

    @Test
    void subeLaFotoConUnNombreGeneradoPorElServidor() throws IOException {
        autorPuedeSubir();
        when(medios.save(any())).thenAnswer(i -> i.getArgument(0));

        MedioEvento m = service.subir(5L, "ana",
                new MockMultipartFile("archivo", "../../etc/passwd.png", "text/html", PNG), "  Afiche  ");

        assertThat(m.getTipo()).isEqualTo(MedioEvento.Tipo.FOTO);
        assertThat(m.getContentType()).isEqualTo("image/png");
        assertThat(m.getDescripcion()).isEqualTo("Afiche");
        assertThat(m.getArchivo()).matches("[0-9a-f-]{36}\\.png");
        assertThat(Files.readAllBytes(directorio.resolve(m.getArchivo()))).isEqualTo(PNG);
        verify(usuarios).bloquear(1L);
    }

    @Test
    void soloElAutorOUnAdminSubenArchivos() {
        when(eventos.findById(5L)).thenReturn(Optional.of(evento));
        when(usuarios.findByUsername("diego")).thenReturn(Optional.of(diego));
        MockMultipartFile foto = new MockMultipartFile("archivo", "a.png", "image/png", PNG);
        assertThatThrownBy(() -> service.subir(5L, "diego", foto, "x")).isInstanceOf(AccessDeniedException.class);

        when(eventos.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.subir(9L, "diego", foto, "x")).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void validaCantidadArchivoYDescripcion() {
        autorPuedeSubir();
        MockMultipartFile foto = new MockMultipartFile("archivo", "a.png", "image/png", PNG);
        when(medios.countByEventoId(5L)).thenReturn((long) MedioService.MAXIMO_POR_EVENTO);
        assertThatThrownBy(() -> service.subir(5L, "ana", foto, "x"))
                .isInstanceOf(SolicitudInvalidaException.class).hasMessageContaining("máximo de 12");

        when(medios.countByEventoId(5L)).thenReturn(0L);
        assertThatThrownBy(() -> service.subir(5L, "ana", null, "x")).isInstanceOf(SolicitudInvalidaException.class);
        assertThatThrownBy(() -> service.subir(5L, "ana", new MockMultipartFile("archivo", new byte[0]), "x"))
                .isInstanceOf(SolicitudInvalidaException.class);
        assertThatThrownBy(() -> service.subir(5L, "ana", foto, "  ")).isInstanceOf(SolicitudInvalidaException.class);
        assertThatThrownBy(() -> service.subir(5L, "ana", foto, "d".repeat(161)))
                .isInstanceOf(SolicitudInvalidaException.class);
        MockMultipartFile html = new MockMultipartFile("archivo", "a.png", "image/png", "<html>".getBytes());
        assertThatThrownBy(() -> service.subir(5L, "ana", html, "x"))
                .isInstanceOf(SolicitudInvalidaException.class).hasMessageContaining("Solo se aceptan");
    }

    @Test
    void validaTamanoPorTipoYCuotaDelUsuario() {
        autorPuedeSubir();
        byte[] fotoGrande = java.util.Arrays.copyOf(JPEG, 21);
        assertThatThrownBy(() -> service.subir(5L, "ana", new MockMultipartFile("archivo", fotoGrande), "x"))
                .isInstanceOf(SolicitudInvalidaException.class);
        // Un video puede pesar mas que una foto, pero no mas de su maximo
        byte[] video = new byte[31];
        System.arraycopy("    ftypisom".getBytes(), 0, video, 0, 12);
        assertThatThrownBy(() -> service.subir(5L, "ana", new MockMultipartFile("archivo", video), "x"))
                .isInstanceOf(SolicitudInvalidaException.class);

        when(medios.bytesSubidosPor(1L)).thenReturn(95L);
        assertThatThrownBy(() -> service.subir(5L, "ana", new MockMultipartFile("archivo", PNG), "x"))
                .isInstanceOf(DemasiadasSolicitudesException.class);
    }

    @Test
    void unAdminPuedeSubirAEventosAjenos() {
        Usuario admin = new Usuario("admin", "admin@correo.cl", "Admin", "hash", "ADMIN");
        ReflectionTestUtils.setField(admin, "id", 3L);
        when(eventos.findById(5L)).thenReturn(Optional.of(evento));
        when(usuarios.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(medios.save(any())).thenAnswer(i -> i.getArgument(0));
        assertThat(service.subir(5L, "admin", new MockMultipartFile("archivo", JPEG), "Foto").getContentType())
                .isEqualTo("image/jpeg");
    }

    @Test
    void siFallaLaCopiaOElRegistroNoQuedanArchivosHuerfanos() throws IOException {
        autorPuedeSubir();
        MultipartFile cortado = mock(MultipartFile.class);
        when(cortado.isEmpty()).thenReturn(false);
        when(cortado.getSize()).thenReturn((long) PNG.length);
        // La primera lectura (cabecera) funciona y la copia falla a medias
        InputStream roto = new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("conexion cortada");
            }
        };
        when(cortado.getInputStream()).thenReturn(new ByteArrayInputStream(PNG), roto);
        assertThatThrownBy(() -> service.subir(5L, "ana", cortado, "x")).isInstanceOf(UncheckedIOException.class);
        assertThat(directorio.toFile().list()).isEmpty();

        when(medios.save(any())).thenThrow(new IllegalStateException("base de datos caida"));
        assertThatThrownBy(() -> service.subir(5L, "ana", new MockMultipartFile("archivo", PNG), "x"))
                .isInstanceOf(IllegalStateException.class);
        assertThat(directorio.toFile().list()).isEmpty();
    }

    @Test
    void archivoIlegibleSeRechaza() throws IOException {
        autorPuedeSubir();
        MultipartFile roto = mock(MultipartFile.class);
        when(roto.isEmpty()).thenReturn(false);
        when(roto.getInputStream()).thenThrow(new IOException("ilegible"));
        assertThatThrownBy(() -> service.subir(5L, "ana", roto, "x"))
                .isInstanceOf(SolicitudInvalidaException.class).hasMessage("No se pudo leer el archivo");
    }

    @Test
    void leeElArchivoSoloSiEstaEnElDirectorio() throws IOException {
        Files.write(directorio.resolve(NOMBRE), PNG);
        when(medios.findByIdAndEventoId(7L, 5L)).thenReturn(Optional.of(medio(NOMBRE, "image/png")));

        ArchivoMedio a = service.leer(5L, 7L);
        assertThat(a.contentType()).isEqualTo("image/png");
        assertThat(a.nombreDescarga()).isEqualTo("medio-7.png");
        assertThat(a.recurso().contentLength()).isEqualTo(PNG.length);

        // Tipo desconocido en la base de datos: se entrega como binario
        when(medios.findByIdAndEventoId(7L, 5L)).thenReturn(Optional.of(medio(NOMBRE, "text/html")));
        assertThat(service.leer(5L, 7L).contentType()).isEqualTo("application/octet-stream");

        // Nombre manipulado en la base de datos o archivo que ya no existe
        when(medios.findByIdAndEventoId(7L, 5L)).thenReturn(Optional.of(medio("../../secreto.png", "image/png")));
        assertThatThrownBy(() -> service.leer(5L, 7L)).isInstanceOf(ResponseStatusException.class);
        when(medios.findByIdAndEventoId(7L, 5L))
                .thenReturn(Optional.of(medio("1f8fad5b-d9cb-469f-a165-70867728950e.png", "image/png")));
        assertThatThrownBy(() -> service.leer(5L, 7L)).isInstanceOf(ResponseStatusException.class);
        when(medios.findByIdAndEventoId(8L, 5L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.leer(5L, 8L)).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void eliminaElArchivoSoloCuandoSeConfirmaLaTransaccion() throws IOException {
        Files.write(directorio.resolve(NOMBRE), PNG);
        MedioEvento m = medio(NOMBRE, "image/png");
        when(medios.findByIdAndEventoId(7L, 5L)).thenReturn(Optional.of(m));
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        TransactionSynchronizationManager.initSynchronization();

        service.eliminar(5L, 7L, "ana");

        verify(medios).delete(m);
        assertThat(directorio.resolve(NOMBRE)).exists();
        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        assertThat(directorio.resolve(NOMBRE)).doesNotExist();
    }

    @Test
    void eliminarExigePermisoYToleraErroresAlBorrar() throws IOException {
        MedioEvento m = medio(NOMBRE, "image/png");
        when(medios.findByIdAndEventoId(7L, 5L)).thenReturn(Optional.of(m));
        when(usuarios.findByUsername("diego")).thenReturn(Optional.of(diego));
        assertThatThrownBy(() -> service.eliminar(5L, 7L, "diego")).isInstanceOf(AccessDeniedException.class);

        // Un directorio con contenido en lugar del archivo: el borrado falla y solo se registra en el log
        Files.createDirectories(directorio.resolve(NOMBRE).resolve("dentro"));
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        TransactionSynchronizationManager.initSynchronization();
        service.eliminar(5L, 7L, "ana");
        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        assertThat(directorio.resolve(NOMBRE)).exists();

        when(medios.findByIdAndEventoId(8L, 5L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.eliminar(5L, 8L, "ana")).isInstanceOf(ResponseStatusException.class);
    }
}
