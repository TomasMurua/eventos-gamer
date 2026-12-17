package com.duoc.seguridadcalidad.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.api.dto.ErrorRespuesta;
import com.duoc.seguridadcalidad.api.dto.LoginRequest;
import com.duoc.seguridadcalidad.api.dto.LoginResponse;
import com.duoc.seguridadcalidad.api.dto.RegistroEmpresaRequest;
import com.duoc.seguridadcalidad.api.dto.RegistroRequest;
import com.duoc.seguridadcalidad.api.dto.RegistroResponse;
import com.duoc.seguridadcalidad.api.error.ConflictoException;
import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;
import com.duoc.seguridadcalidad.api.security.IntentosLogin;
import com.duoc.seguridadcalidad.api.security.JwtService;
import com.duoc.seguridadcalidad.api.security.LimiteFrecuencia;
import com.duoc.seguridadcalidad.api.security.TokensRevocados;
import com.duoc.seguridadcalidad.api.service.RegistroService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    UsuarioRepository usuarios;

    @Mock
    RegistroService registro;

    /** BCrypt de costo bajo para que la prueba sea rapida. */
    final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    final JwtService jwt = new JwtService("clave-de-pruebas-que-tiene-mas-de-32-bytes-de-largo", 30, 12);
    final LimiteFrecuencia limites = new LimiteFrecuencia();
    final TokensRevocados revocados = new TokensRevocados();
    AuthController controller;
    Usuario ana;

    @BeforeEach
    void preparar() {
        controller = new AuthController(usuarios, encoder, jwt, new IntentosLogin(2, 20, 15), registro, limites, revocados, 1, 60);
        ana = new Usuario("ana", "ana@correo.cl", "Ana Rojas", encoder.encode("Gamer2026!"), "USER");
    }

    static MockHttpServletRequest desde(String ip) {
        MockHttpServletRequest r = new MockHttpServletRequest();
        r.setRemoteAddr(ip);
        return r;
    }

    @Test
    void loginCorrectoDevuelveElToken() {
        when(usuarios.findFirstByUsernameIgnoreCaseOrEmailIgnoreCase("ana", "ana")).thenReturn(Optional.of(ana));
        ResponseEntity<?> r = controller.login(new LoginRequest(" ana ", "Gamer2026!"), desde("1.1.1.1"));
        assertThat(r.getStatusCode().value()).isEqualTo(200);
        LoginResponse body = (LoginResponse) r.getBody();
        assertThat(body.tipo()).isEqualTo("Bearer");
        assertThat(body.expiraEnSegundos()).isEqualTo(1800);
        assertThat(jwt.validar(body.token())).get().extracting(c -> c.getSubject()).isEqualTo("ana");
    }

    @Test
    void mismoMensajeParaClaveIncorrectaUsuarioInexistenteYCuentaInactiva() {
        when(usuarios.findFirstByUsernameIgnoreCaseOrEmailIgnoreCase("ana", "ana")).thenReturn(Optional.of(ana));
        when(usuarios.findFirstByUsernameIgnoreCaseOrEmailIgnoreCase("nadie", "nadie")).thenReturn(Optional.empty());
        ResponseEntity<?> clave = controller.login(new LoginRequest("ana", "otra"), desde("2.2.2.2"));
        ResponseEntity<?> nadie = controller.login(new LoginRequest("nadie", "otra"), desde("2.2.2.3"));
        ana.setActivo(false);
        ResponseEntity<?> inactiva = controller.login(new LoginRequest("ana", "Gamer2026!"), desde("2.2.2.4"));

        for (ResponseEntity<?> r : java.util.List.of(clave, nadie, inactiva)) {
            assertThat(r.getStatusCode().value()).isEqualTo(401);
            assertThat(((ErrorRespuesta) r.getBody()).mensaje()).isEqualTo("Usuario o contraseña incorrectos");
        }
    }

    @Test
    void bloqueaTrasLosFallosConfigurados() {
        when(usuarios.findFirstByUsernameIgnoreCaseOrEmailIgnoreCase("ana", "ana")).thenReturn(Optional.of(ana));
        controller.login(new LoginRequest("ana", "mala1"), desde("3.3.3.3"));
        controller.login(new LoginRequest("ana", "mala2"), desde("3.3.3.3"));
        ResponseEntity<?> r = controller.login(new LoginRequest("ana", "Gamer2026!"), desde("3.3.3.3"));
        assertThat(r.getStatusCode().value()).isEqualTo(429);
    }

    @Test
    void registroExitosoConsumeElCupoYElFallidoLoDevuelve() {
        RegistroRequest req = new RegistroRequest("Camila", "camila", "camila@correo.cl", "Torneos2026x");
        when(registro.registrar(any())).thenThrow(new ConflictoException("ya existe"))
                .thenReturn(new Usuario("camila", "camila@correo.cl", "Camila", "hash", "USER"));

        assertThatThrownBy(() -> controller.registrar(req, desde("4.4.4.4"))).isInstanceOf(ConflictoException.class);
        // El intento rechazado no gasto el unico cupo de la IP
        ResponseEntity<?> creado = controller.registrar(req, desde("4.4.4.4"));
        assertThat(creado.getStatusCode().value()).isEqualTo(201);
        assertThat(((RegistroResponse) creado.getBody()).username()).isEqualTo("camila");

        ResponseEntity<?> otro = controller.registrar(req, desde("4.4.4.4"));
        assertThat(otro.getStatusCode().value()).isEqualTo(429);
    }

    @Test
    void paraLogQuitaSaltosDeLineaYAcorta() {
        assertThat(AuthController.paraLog("ana\nINFO falso")).isEqualTo("ana_INFO falso");
        assertThat(AuthController.paraLog("x".repeat(50))).isEqualTo("x".repeat(40) + "...");
        assertThat(AuthController.paraLog("corto")).isEqualTo("corto");
    }

    @Test
    void registroDeEmpresaUsaElMismoCupoPorIp() {
        RegistroEmpresaRequest req = new RegistroEmpresaRequest("Pixel Co", "pixelco", "v@pixel.cl", "Marcas2026xy");
        when(registro.registrarEmpresa(any()))
                .thenReturn(new Usuario("pixelco", "v@pixel.cl", "Pixel Co", "hash", "EMPRESA"));

        ResponseEntity<?> creado = controller.registrarEmpresa(req, desde("5.5.5.5"));
        assertThat(creado.getStatusCode().value()).isEqualTo(201);
        assertThat(((RegistroResponse) creado.getBody()).nombre()).isEqualTo("Pixel Co");
        assertThat(controller.registrarEmpresa(req, desde("5.5.5.5")).getStatusCode().value()).isEqualTo(429);
    }

    static MockHttpServletRequest conToken(String token) {
        MockHttpServletRequest r = desde("6.6.6.6");
        if (token != null) {
            r.addHeader("Authorization", "Bearer " + token);
        }
        return r;
    }

    @Test
    void renuevaYSiElMismoTokenSeReusaCortaLaSesion() {
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        String token = jwt.generar(ana);
        var claims = jwt.validar(token).orElseThrow();

        ResponseEntity<?> r = controller.renovar(conToken(token));

        assertThat(r.getStatusCode().value()).isEqualTo(200);
        LoginResponse nuevo = (LoginResponse) r.getBody();
        assertThat(nuevo.token()).isNotEqualTo(token);
        assertThat(nuevo.username()).isEqualTo("ana");
        var nuevosClaims = jwt.validar(nuevo.token()).orElseThrow();
        assertThat(revocados.revocado(nuevosClaims.getId(), nuevosClaims.get("sid", String.class))).isFalse();

        // Segunda renovacion con el mismo token: alguien mas lo tiene, se corta toda la sesion (tambien el nuevo)
        assertThat(controller.renovar(conToken(token)).getStatusCode().value()).isEqualTo(401);
        assertThat(revocados.revocado(nuevosClaims.getId(), nuevosClaims.get("sid", String.class))).isTrue();
        assertThat(revocados.revocado(claims.getId(), claims.get("sid", String.class))).isTrue();
    }

    @Test
    void noRenuevaCuentasDesactivadasNiSinToken() {
        String token = jwt.generar(ana);
        ana.setActivo(false);
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        assertThat(controller.renovar(conToken(token)).getStatusCode().value()).isEqualTo(401);

        assertThatThrownBy(() -> controller.renovar(conToken(null))).isInstanceOf(ResponseStatusException.class);
        MockHttpServletRequest basic = desde("6.6.6.6");
        basic.addHeader("Authorization", "Basic YW5h");
        assertThatThrownBy(() -> controller.renovar(basic)).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> controller.salir(conToken("no-es-un-token")))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void salirRevocaElTokenYTodaLaSesion() {
        String token = jwt.generar(ana);
        var claims = jwt.validar(token).orElseThrow();
        controller.salir(conToken(token));
        assertThat(revocados.revocado(claims.getId(), null)).isTrue();
        assertThat(revocados.revocado("otro-token-de-la-misma-sesion", claims.get("sid", String.class))).isTrue();
    }
}
