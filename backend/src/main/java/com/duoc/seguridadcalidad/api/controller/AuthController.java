package com.duoc.seguridadcalidad.api.controller;

import com.duoc.seguridadcalidad.api.dto.ErrorRespuesta;
import com.duoc.seguridadcalidad.api.dto.LoginRequest;
import com.duoc.seguridadcalidad.api.dto.LoginResponse;
import com.duoc.seguridadcalidad.api.dto.RegistroEmpresaRequest;
import com.duoc.seguridadcalidad.api.dto.RegistroRequest;
import com.duoc.seguridadcalidad.api.dto.RegistroResponse;
import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;
import com.duoc.seguridadcalidad.api.security.IntentosLogin;
import com.duoc.seguridadcalidad.api.security.JwtService;
import com.duoc.seguridadcalidad.api.security.LimiteFrecuencia;
import com.duoc.seguridadcalidad.api.security.TokensRevocados;
import com.duoc.seguridadcalidad.api.service.RegistroService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger("seguridad");

    private static final String PREFIJO_BEARER = "Bearer ";

    /** Mismo mensaje para usuario inexistente y clave incorrecta, asi no se puede saber que cuentas existen. */
    private static final String CREDENCIALES_INVALIDAS = "Usuario o contraseña incorrectos";

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final IntentosLogin intentos;
    private final RegistroService registro;
    private final LimiteFrecuencia limites;
    private final TokensRevocados revocados;
    private final int maxRegistrosPorIp;
    private final Duration ventanaRegistros;
    private final String hashFicticio;

    public AuthController(UsuarioRepository usuarios, PasswordEncoder passwordEncoder, JwtService jwtService,
                          IntentosLogin intentos, RegistroService registro, LimiteFrecuencia limites,
                          TokensRevocados revocados,
                          @Value("${app.registro.max-por-ip:5}") int maxRegistrosPorIp,
                          @Value("${app.registro.minutos-ventana:60}") long minutosVentana) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.intentos = intentos;
        this.registro = registro;
        this.limites = limites;
        this.revocados = revocados;
        this.maxRegistrosPorIp = maxRegistrosPorIp;
        this.ventanaRegistros = Duration.ofMinutes(minutosVentana);
        // Cuando el usuario no existe se compara contra este hash, para que la respuesta tarde lo mismo.
        // Es el hash de una clave aleatoria que se genera al arrancar: no hay ninguna clave escrita en el codigo.
        byte[] aleatorio = new byte[32];
        new SecureRandom().nextBytes(aleatorio);
        this.hashFicticio = passwordEncoder.encode(Base64.getEncoder().encodeToString(aleatorio));
    }

    /** Publica: recibe usuario (o correo) y contrasena, y devuelve un token JWT. */
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        String ip = http.getRemoteAddr();
        Optional<Usuario> encontrado = usuarios.findFirstByUsernameIgnoreCaseOrEmailIgnoreCase(
                request.username().trim(), request.username().trim());
        // El contador usa la cuenta real (asi "ana" y "ana@eventosgamer.cl" suman al mismo contador)
        String cuenta = encontrado.map(Usuario::getUsername).orElse(IntentosLogin.normalizar(request.username()));

        if (intentos.bloqueado(cuenta, ip)) {
            log.warn("Login bloqueado por exceso de intentos: cuenta={} ip={}", paraLog(cuenta), ip);
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(new ErrorRespuesta(429, "Demasiados intentos fallidos. Espera unos minutos."));
        }

        String hash = encontrado.map(Usuario::getPasswordHash).orElse(hashFicticio);
        boolean claveValida = passwordEncoder.matches(request.password(), hash);

        if (encontrado.isEmpty() || !claveValida || !encontrado.get().isActivo()) {
            intentos.registrarFallo(cuenta, ip);
            log.warn("Login fallido: cuenta={} ip={}", paraLog(cuenta), ip);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorRespuesta(401, CREDENCIALES_INVALIDAS));
        }

        Usuario usuario = encontrado.get();
        intentos.registrarExito(cuenta, ip);
        log.info("Login exitoso: cuenta={} ip={}", usuario.getUsername(), ip);
        String token = jwtService.generar(usuario);
        return ResponseEntity.ok(new LoginResponse(token, "Bearer", jwtService.duracionEnSegundos(),
                usuario.getUsername(), usuario.getNombre(), usuario.getRol()));
    }

    /**
     * Publica: crea una cuenta con rol USER. La contrasena se guarda solo como hash BCrypt.
     * Se limita la cantidad de cuentas creadas por IP (o por red /64 en IPv6) para frenar la creacion masiva.
     * Solo cuentan los registros exitosos: un error de tipeo no consume el cupo.
     */
    @PostMapping("/registro")
    public ResponseEntity<?> registrar(@Valid @RequestBody RegistroRequest request, HttpServletRequest http) {
        return crearCuenta(http, () -> registro.registrar(request));
    }

    /**
     * Publica: crea una cuenta de empresa (rol EMPRESA) para administrar marcas. Comparte el limite de cuentas
     * nuevas por IP con el registro de personas.
     */
    @PostMapping("/registro-empresa")
    public ResponseEntity<?> registrarEmpresa(@Valid @RequestBody RegistroEmpresaRequest request,
                                              HttpServletRequest http) {
        return crearCuenta(http, () -> registro.registrarEmpresa(request));
    }

    private ResponseEntity<?> crearCuenta(HttpServletRequest http, Supplier<Usuario> crear) {
        String ip = http.getRemoteAddr();
        String clave = "registro:" + LimiteFrecuencia.grupoIp(ip);
        if (!limites.intentar(clave, maxRegistrosPorIp, ventanaRegistros)) {
            log.warn("Registro bloqueado por exceso de cuentas nuevas: ip={}", ip);
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(new ErrorRespuesta(429, "Se crearon demasiadas cuentas desde tu red. Intenta más tarde."));
        }
        Usuario nuevo;
        try {
            nuevo = crear.get();
        } catch (RuntimeException e) {
            // Un registro rechazado (clave debil, duplicado) no consume el cupo de la IP
            limites.liberar(clave);
            throw e;
        }
        log.info("Cuenta registrada: cuenta={} rol={} ip={}", nuevo.getUsername(), nuevo.getRol(), ip);
        return ResponseEntity.status(HttpStatus.CREATED).body(new RegistroResponse(nuevo.getUsername(), nuevo.getNombre()));
    }

    /**
     * Privada: cambia el token vigente por uno nuevo de la misma sesion. El token anterior queda revocado, asi que
     * no sirve para una segunda renovacion ni para seguir llamando a la API. La sesion no se puede alargar mas alla
     * del maximo desde el login: despues hay que volver a ingresar.
     */
    @PostMapping("/renovar")
    public ResponseEntity<?> renovar(HttpServletRequest http) {
        Claims claims = claimsDelHeader(http);
        Optional<Usuario> usuario = usuarios.findByUsername(claims.getSubject()).filter(Usuario::isActivo);
        Optional<JwtService.TokenEmitido> nuevo = usuario.flatMap(u -> jwtService.renovar(claims, u));
        if (nuevo.isEmpty()) {
            log.warn("Renovacion de token rechazada: cuenta={} ip={}", claims.getSubject(), http.getRemoteAddr());
            return sesionExpirada();
        }
        if (!revocados.marcarRenovado(claims.getId(), claims.getExpiration().toInstant())) {
            // El mismo token se uso dos veces para renovar: alguien mas lo tiene. Se corta toda la sesion.
            revocados.revocarSesion(jwtService.sesion(claims), finDeSesion(claims));
            log.warn("Token reutilizado para renovar, se cierra la sesion: cuenta={} ip={}", claims.getSubject(),
                    http.getRemoteAddr());
            return sesionExpirada();
        }
        Usuario u = usuario.get();
        log.info("Token renovado: cuenta={} ip={}", u.getUsername(), http.getRemoteAddr());
        return ResponseEntity.ok(new LoginResponse(nuevo.get().token(), "Bearer", nuevo.get().expiraEnSegundos(),
                u.getUsername(), u.getNombre(), u.getRol()));
    }

    /**
     * Privada: cierra la sesion. El token y todos los que se renueven desde el mismo login quedan revocados, aunque
     * alguien los haya copiado.
     */
    @PostMapping("/salir")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void salir(HttpServletRequest http) {
        Claims claims = claimsDelHeader(http);
        revocados.revocar(claims.getId(), claims.getExpiration().toInstant());
        revocados.revocarSesion(jwtService.sesion(claims), finDeSesion(claims));
        log.info("Sesion cerrada: cuenta={} ip={}", claims.getSubject(), http.getRemoteAddr());
    }

    private Instant finDeSesion(Claims claims) {
        return jwtService.finDeSesion(claims).orElse(claims.getExpiration().toInstant());
    }

    private static ResponseEntity<ErrorRespuesta> sesionExpirada() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ErrorRespuesta(401, "La sesión expiró. Vuelve a ingresar."));
    }

    /**
     * Claims del token de la peticion. Estas rutas exigen autenticacion, asi que el filtro JWT ya valido la firma, la
     * expiracion y que no este revocado; si de todas formas falta, se responde 401.
     */
    private Claims claimsDelHeader(HttpServletRequest http) {
        String header = http.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(PREFIJO_BEARER)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return jwtService.validar(header.substring(PREFIJO_BEARER.length()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    /** Quita saltos de linea y caracteres de control (evita falsificar lineas del log) y limita el largo. */
    static String paraLog(String texto) {
        String limpio = texto.replaceAll("[\\p{Cntrl}]", "_");
        return limpio.length() > 40 ? limpio.substring(0, 40) + "..." : limpio;
    }
}
