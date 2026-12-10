package com.duoc.seguridadcalidad.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.api.dto.ActualizarUsuarioRequest;
import com.duoc.seguridadcalidad.api.dto.NuevoUsuarioRequest;
import com.duoc.seguridadcalidad.api.dto.UsuarioAdminDto;
import com.duoc.seguridadcalidad.api.error.ConflictoException;
import com.duoc.seguridadcalidad.api.error.SolicitudInvalidaException;
import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class AdminUsuariosServiceTest {

    @Mock
    UsuarioRepository usuarios;

    @Mock
    PasswordEncoder encoder;

    @InjectMocks
    AdminUsuariosService service;

    static Usuario usuario(long id, String username, String rol) {
        Usuario u = new Usuario(username, username + "@correo.cl", "Nombre " + username, "hash", rol);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    @Test
    void listarSinTextoDevuelveTodasYConTextoEscapaComodines() {
        when(usuarios.findAllByOrderByIdAsc()).thenReturn(List.of(usuario(1, "ana", "USER")));
        assertThat(service.listar(null)).extracting(UsuarioAdminDto::username).containsExactly("ana");
        assertThat(service.listar("   ")).hasSize(1);

        when(usuarios.buscar("%50!%!_a!!b%")).thenReturn(List.of());
        assertThat(service.listar("  50%_A!B ")).isEmpty();
        verify(usuarios).buscar("%50!%!_a!!b%");
    }

    @Test
    void obtenerCuentaInexistenteDa404() {
        when(usuarios.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.obtener(9L)).isInstanceOf(ResponseStatusException.class);
        when(usuarios.findById(1L)).thenReturn(Optional.of(usuario(1, "ana", "USER")));
        assertThat(service.obtener(1L).email()).isEqualTo("ana@correo.cl");
    }

    @Test
    void crearRechazaDuplicadosAunqueLleguenAlMismoTiempo() {
        NuevoUsuarioRequest r = new NuevoUsuarioRequest("Nueva", "nueva", "nueva@correo.cl", "Torneos2026x", "USER");
        when(usuarios.existsByUsernameIgnoreCaseOrEmailIgnoreCase("nueva", "nueva@correo.cl")).thenReturn(true);
        assertThatThrownBy(() -> service.crear(r, "admin")).isInstanceOf(ConflictoException.class);

        // La restriccion UNIQUE frena el segundo de dos registros simultaneos
        when(usuarios.existsByUsernameIgnoreCaseOrEmailIgnoreCase("nueva", "nueva@correo.cl")).thenReturn(false);
        when(encoder.encode("Torneos2026x")).thenReturn("hash");
        when(usuarios.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("duplicado"));
        assertThatThrownBy(() -> service.crear(r, "admin")).isInstanceOf(ConflictoException.class)
                .hasMessage(RegistroService.YA_REGISTRADO);
    }

    @Test
    void crearGuardaElHashYNormalizaLosDatos() {
        NuevoUsuarioRequest r = new NuevoUsuarioRequest("  Ana   Maria ", " anam ", " AnaM@Correo.CL ", "Torneos2026x",
                "ADMIN");
        when(encoder.encode("Torneos2026x")).thenReturn("hash-bcrypt");
        when(usuarios.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));

        UsuarioAdminDto dto = service.crear(r, "admin");

        assertThat(dto.username()).isEqualTo("anam");
        assertThat(dto.email()).isEqualTo("anam@correo.cl");
        assertThat(dto.nombre()).isEqualTo("Ana Maria");
        assertThat(dto.rol()).isEqualTo("ADMIN");
    }

    @Test
    void siempreQuedaAlMenosUnAdministradorActivo() {
        Usuario admin = usuario(1, "admin", "ADMIN");
        Usuario otro = usuario(2, "otro", "ADMIN");
        when(usuarios.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(usuarios.findById(2L)).thenReturn(Optional.of(otro));
        // Solo queda un administrador activo (por ejemplo, otro admin se quito el rol al mismo tiempo)
        when(usuarios.bloquearAdministradoresActivos()).thenReturn(List.of(otro));

        assertThatThrownBy(() -> service.actualizar(2L,
                new ActualizarUsuarioRequest("Otro", "otro@correo.cl", "USER", true, 0L), "admin"))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("Debe quedar al menos un administrador activo");
        verify(usuarios, never()).saveAndFlush(any());
    }

    @Test
    void administradorNoSeQuitaElRolASiMismo() {
        Usuario admin = usuario(1, "admin", "ADMIN");
        when(usuarios.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(usuarios.findById(1L)).thenReturn(Optional.of(admin));
        assertThatThrownBy(() -> service.actualizar(1L,
                new ActualizarUsuarioRequest("Admin", "admin@correo.cl", "ADMIN", false, 0L), "admin"))
                .isInstanceOf(SolicitudInvalidaException.class);
    }

    @Test
    void actualizarCuentaInactivaOConCarreraDeCorreo() {
        Usuario admin = usuario(1, "admin", "ADMIN");
        Usuario inactivo = usuario(3, "viejo", "ADMIN");
        inactivo.setActivo(false);
        when(usuarios.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(usuarios.findById(3L)).thenReturn(Optional.of(inactivo));
        when(usuarios.existsByEmailIgnoreCaseAndIdNot("viejo@correo.cl", 3L)).thenReturn(false);
        // Un administrador inactivo no cuenta: quitarle el rol no revisa el minimo
        when(usuarios.saveAndFlush(inactivo)).thenThrow(new DataIntegrityViolationException("correo"));

        assertThatThrownBy(() -> service.actualizar(3L,
                new ActualizarUsuarioRequest("Viejo", "viejo@correo.cl", "USER", false, 0L), "admin"))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("El correo ya está registrado en otra cuenta");
        verify(usuarios, never()).bloquearAdministradoresActivos();
    }

    @Test
    void otroAdministradorGuardaEntreLaLecturaYLaEscritura() {
        Usuario admin = usuario(1, "admin", "ADMIN");
        Usuario cuenta = usuario(4, "vale", "USER");
        when(usuarios.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(usuarios.findById(4L)).thenReturn(Optional.of(cuenta));
        // La version coincidia al leer, pero el UPDATE encuentra otra: Hibernate lanza el error de bloqueo optimista
        when(usuarios.saveAndFlush(cuenta)).thenThrow(new ObjectOptimisticLockingFailureException(Usuario.class, 4L));

        assertThatThrownBy(() -> service.actualizar(4L,
                new ActualizarUsuarioRequest("Vale", "vale@correo.cl", "USER", true, 0L), "admin"))
                .isInstanceOf(ConflictoException.class)
                .hasMessage(AdminUsuariosService.CAMBIADA_POR_OTRO);
    }

    @Test
    void actualizarSinAdministradorEnLaBaseDeDatos() {
        when(usuarios.findByUsername("fantasma")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.actualizar(1L,
                new ActualizarUsuarioRequest("X", "x@correo.cl", "USER", true, 0L), "fantasma"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void cambiarClaveValidaLaPoliticaYAnotaLaHora() {
        Usuario cuenta = usuario(5, "diego", "USER");
        when(usuarios.findById(5L)).thenReturn(Optional.of(cuenta));
        assertThatThrownBy(() -> service.cambiarClave(5L, "Diego2026xx", "admin"))
                .isInstanceOf(SolicitudInvalidaException.class);

        when(encoder.encode("Torneos2026x")).thenReturn("nuevo-hash");
        service.cambiarClave(5L, "Torneos2026x", "admin");
        assertThat(cuenta.getPasswordHash()).isEqualTo("nuevo-hash");
        assertThat(cuenta.getClaveCambiadaEn()).isNotNull();
        assertThat(cuenta.getClaveCambiadaEn().getNano()).isZero();
    }

    @Test
    void normalizaCorreoNombreYTextoBuscado() {
        assertThat(AdminUsuariosService.normalizarCorreo(" A@B.CL ")).isEqualTo("a@b.cl");
        assertThat(AdminUsuariosService.normalizarNombre("  Ana \t  Rojas ")).isEqualTo("Ana Rojas");
        assertThat(AdminUsuariosService.escaparLike("a!%_")).isEqualTo("a!!!%!_");
    }
}
