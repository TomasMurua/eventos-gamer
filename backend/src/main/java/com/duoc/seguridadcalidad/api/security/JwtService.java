package com.duoc.seguridadcalidad.api.security;

import com.duoc.seguridadcalidad.api.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Emite, valida y renueva los tokens JWT (HS256) que usan las API privadas. Cada token dura 30 minutos y se puede
 * renovar mientras la sesion este activa, hasta un maximo de horas desde el login (claim "ini"). Todos los tokens de
 * un mismo login comparten el claim "sid", que permite cortar la sesion completa. Los tokens emitidos antes del
 * ultimo arranque del backend no se aceptan: un reinicio cierra todas las sesiones.
 */
@Service
public class JwtService {

    static final String EMISOR = "ljcs-api";
    static final String INICIO_SESION = "ini";
    static final String SESION = "sid";
    static final int LARGO_MINIMO_SECRETO = 32;

    /** Token nuevo y los segundos que le quedan de vida. */
    public record TokenEmitido(String token, long expiraEnSegundos) {
    }

    private final SecretKey clave;
    private final Duration duracion;
    private final Duration sesionMaxima;
    private final Instant arranque = Instant.now().truncatedTo(ChronoUnit.SECONDS);

    public JwtService(@Value("${jwt.secret:}") String secreto,
                      @Value("${jwt.expiracion-minutos:30}") long minutos,
                      @Value("${jwt.sesion-maxima-horas:12}") long horasSesion) {
        // El secreto llega por variable de entorno (JWT_SECRET). Sin un secreto largo la API no arranca.
        if (secreto == null || secreto.getBytes(StandardCharsets.UTF_8).length < LARGO_MINIMO_SECRETO) {
            throw new IllegalStateException(
                    "JWT_SECRET no esta definido o tiene menos de " + LARGO_MINIMO_SECRETO + " bytes");
        }
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.duracion = Duration.ofMinutes(minutos);
        this.sesionMaxima = Duration.ofHours(horasSesion);
    }

    /** Token de un login nuevo: la sesion empieza ahora. */
    public String generar(Usuario usuario) {
        Instant ahora = Instant.now();
        return emitir(usuario, UUID.randomUUID().toString(), ahora, ahora, ahora.plus(duracion));
    }

    /**
     * Token nuevo para la misma sesion, si no paso el maximo desde el login. Conserva la hora de inicio de la
     * sesion y nunca vence despues de ese maximo.
     */
    public Optional<TokenEmitido> renovar(Claims anteriores, Usuario usuario) {
        Optional<Instant> fin = finDeSesion(anteriores);
        String sid = sesion(anteriores);
        Date expiraAnterior = anteriores.getExpiration();
        if (fin.isEmpty() || sid == null || expiraAnterior == null) {
            return Optional.empty();
        }
        Instant ahora = Instant.now();
        Instant limite = fin.get();
        // Al final de la sesion el token ya no se puede alargar: se pide ingresar de nuevo
        if (!limite.isAfter(expiraAnterior.toInstant())) {
            return Optional.empty();
        }
        Instant expira = ahora.plus(duracion).isAfter(limite) ? limite : ahora.plus(duracion);
        Instant inicioSesion = limite.minus(sesionMaxima);
        String token = emitir(usuario, sid, inicioSesion, ahora, expira);
        return Optional.of(new TokenEmitido(token, Duration.between(ahora, expira).toSeconds()));
    }

    /** Identificador de la sesion (login) a la que pertenece el token. */
    public String sesion(Claims claims) {
        return claims.get(SESION, String.class);
    }

    /** Hora en que termina la sesion del token (inicio del login mas el maximo de horas). */
    public Optional<Instant> finDeSesion(Claims claims) {
        Long inicio = claims.get(INICIO_SESION, Long.class);
        return inicio == null ? Optional.empty() : Optional.of(Instant.ofEpochSecond(inicio).plus(sesionMaxima));
    }

    private String emitir(Usuario usuario, String sid, Instant inicioSesion, Instant ahora, Instant expira) {
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(EMISOR)
                .subject(usuario.getUsername())
                .claim("rol", usuario.getRol())
                .claim(SESION, sid)
                .claim(INICIO_SESION, inicioSesion.getEpochSecond())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(expira))
                .signWith(clave, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Devuelve los claims si la firma (solo HS256), el emisor y la expiracion son validos y el token se emitio
     * despues del ultimo arranque del backend.
     */
    public Optional<Claims> validar(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(clave)
                    .requireIssuer(EMISOR)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            Date emitido = claims.getIssuedAt();
            if (emitido == null || emitido.toInstant().isBefore(arranque)) {
                return Optional.empty();
            }
            return Optional.of(claims);
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public long duracionEnSegundos() {
        return duracion.toSeconds();
    }
}
