package com.duoc.seguridadcalidad.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.api.dto.RegistroEmpresaRequest;
import com.duoc.seguridadcalidad.api.dto.RegistroRequest;
import com.duoc.seguridadcalidad.api.error.ConflictoException;
import com.duoc.seguridadcalidad.api.error.SolicitudInvalidaException;
import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class RegistroServiceTest {

    @Mock
    UsuarioRepository usuarios;

    @Mock
    PasswordEncoder encoder;

    @InjectMocks
    RegistroService service;

    @Test
    void registraComoUserConDatosNormalizados() {
        when(encoder.encode("Torneos2026x")).thenReturn("hash-bcrypt");
        when(usuarios.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));

        Usuario u = service.registrar(new RegistroRequest("  Camila   Soto ", " camila ", " Camila@Correo.CL ",
                "Torneos2026x"));

        assertThat(u.getUsername()).isEqualTo("camila");
        assertThat(u.getEmail()).isEqualTo("camila@correo.cl");
        assertThat(u.getNombre()).isEqualTo("Camila Soto");
        assertThat(u.getRol()).isEqualTo("USER");
        assertThat(u.getPasswordHash()).isEqualTo("hash-bcrypt");
    }

    @Test
    void rechazaCuentasRepetidasInclusoEnRegistrosSimultaneos() {
        RegistroRequest r = new RegistroRequest("Camila", "camila", "camila@correo.cl", "Torneos2026x");
        when(usuarios.existsByUsernameIgnoreCaseOrEmailIgnoreCase("camila", "camila@correo.cl")).thenReturn(true);
        assertThatThrownBy(() -> service.registrar(r)).isInstanceOf(ConflictoException.class)
                .hasMessage(RegistroService.YA_REGISTRADO);

        when(usuarios.existsByUsernameIgnoreCaseOrEmailIgnoreCase("camila", "camila@correo.cl")).thenReturn(false);
        when(encoder.encode(any())).thenReturn("hash");
        when(usuarios.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("uk_email"));
        assertThatThrownBy(() -> service.registrar(r)).isInstanceOf(ConflictoException.class);
    }

    @Test
    void politicaDeContrasenas() {
        // Mas de 72 bytes en UTF-8 aunque tenga menos de 64 caracteres
        assertThatThrownBy(() -> RegistroService.validarClave("Ññ1" + "ñ".repeat(40), "camila", "c@correo.cl"))
                .isInstanceOf(SolicitudInvalidaException.class).hasMessage("La contraseña es demasiado larga");
        assertThatThrownBy(() -> RegistroService.validarClave("sinmayuscula1", "camila", "c@correo.cl"))
                .isInstanceOf(SolicitudInvalidaException.class);
        assertThatThrownBy(() -> RegistroService.validarClave("SINMINUSCULA1", "camila", "c@correo.cl"))
                .isInstanceOf(SolicitudInvalidaException.class);
        assertThatThrownBy(() -> RegistroService.validarClave("SinNumeroAlguno", "camila", "c@correo.cl"))
                .isInstanceOf(SolicitudInvalidaException.class);
        assertThatThrownBy(() -> RegistroService.validarClave("MiCAMILA2026", "camila", "c@correo.cl"))
                .isInstanceOf(SolicitudInvalidaException.class)
                .hasMessage("La contraseña no puede contener tu nombre de usuario ni tu correo");
        assertThatThrownBy(() -> RegistroService.validarClave("Xsoto2026xx", "camila", "soto@correo.cl"))
                .isInstanceOf(SolicitudInvalidaException.class);
        // Una parte local del correo muy corta (menos de 3 letras) no se revisa
        assertThatCode(() -> RegistroService.validarClave("Clave2026ab", "camila", "ab@correo.cl"))
                .doesNotThrowAnyException();
        // Un correo sin @ se compara completo
        assertThatThrownBy(() -> RegistroService.validarClave("Xsinarroba2026", "camila", "sinarroba"))
                .isInstanceOf(SolicitudInvalidaException.class);
        assertThatCode(() -> RegistroService.validarClave("Torneos2026x", "camila", "camila@correo.cl"))
                .doesNotThrowAnyException();
    }

    @Test
    void registraEmpresasConRolEmpresa() {
        when(encoder.encode("Marcas2026xy")).thenReturn("hash-bcrypt");
        when(usuarios.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));

        Usuario u = service.registrarEmpresa(new RegistroEmpresaRequest(
                " Pixel   & Co. ", "pixelco", "Ventas@Pixel.cl", "Marcas2026xy"));

        assertThat(u.getRol()).isEqualTo("EMPRESA");
        assertThat(u.getNombre()).isEqualTo("Pixel & Co.");
        assertThat(u.getEmail()).isEqualTo("ventas@pixel.cl");
        assertThat(u.esEmpresa()).isTrue();
    }
}
