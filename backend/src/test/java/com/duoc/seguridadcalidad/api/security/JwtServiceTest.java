package com.duoc.seguridadcalidad.api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.duoc.seguridadcalidad.api.model.Usuario;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    static final String SECRETO = "clave-de-pruebas-que-tiene-mas-de-32-bytes-de-largo";

    final JwtService jwt = new JwtService(SECRETO, 30, 12);
    final Usuario ana = new Usuario("ana", "ana@correo.cl", "Ana", "hash", "USER");

    @Test
    void noArrancaSinUnSecretoLargo() {
        assertThatThrownBy(() -> new JwtService("corto", 30, 12)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
        assertThatThrownBy(() -> new JwtService(null, 30, 12)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new JwtService("", 30, 12)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void generaYValidaElToken() {
        String token = jwt.generar(ana);
        var claims = jwt.validar(token).orElseThrow();
        assertThat(claims.getSubject()).isEqualTo("ana");
        assertThat(claims.getIssuer()).isEqualTo(JwtService.EMISOR);
        assertThat(claims.get("rol", String.class)).isEqualTo("USER");
        assertThat(claims.getId()).isNotBlank();
        assertThat(claims.getExpiration()).isAfter(claims.getIssuedAt());
        assertThat(jwt.duracionEnSegundos()).isEqualTo(1800);
    }

    @Test
    void rechazaTokensManipuladosVencidosODeOtroEmisor() {
        String token = jwt.generar(ana);
        assertThat(jwt.validar(token + "x")).isEmpty();
        assertThat(jwt.validar("no-es-un-token")).isEmpty();
        assertThat(jwt.validar("")).isEmpty();
        // Firmado con otra clave
        assertThat(new JwtService(SECRETO + "-otra", 30, 12).validar(token)).isEmpty();
        // Vencido
        assertThat(jwt.validar(new JwtService(SECRETO, -1, 12).generar(ana))).isEmpty();
        // Misma clave pero otro emisor
        String otroEmisor = Jwts.builder().issuer("otro").subject("ana").issuedAt(new Date())
                .signWith(Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8))).compact();
        assertThat(jwt.validar(otroEmisor)).isEmpty();
        // Sin firma (alg none)
        String sinFirma = Jwts.builder().issuer(JwtService.EMISOR).subject("admin").compact();
        assertThat(jwt.validar(sinFirma)).isEmpty();
    }

    @Test
    void renuevaDentroDeLaMismaSesionConservandoElInicioYLaSesion() {
        var anterior = jwt.validar(jwt.generar(ana)).orElseThrow();
        var renovado = jwt.renovar(anterior, ana).orElseThrow();
        var claims = jwt.validar(renovado.token()).orElseThrow();

        assertThat(claims.getId()).isNotEqualTo(anterior.getId());
        assertThat(claims.get(JwtService.SESION, String.class)).isEqualTo(anterior.get(JwtService.SESION, String.class));
        assertThat(claims.get(JwtService.INICIO_SESION, Long.class))
                .isEqualTo(anterior.get(JwtService.INICIO_SESION, Long.class));
        assertThat(renovado.expiraEnSegundos()).isBetween(1790L, 1800L);
        assertThat(jwt.finDeSesion(claims)).contains(Instant.ofEpochSecond(
                claims.get(JwtService.INICIO_SESION, Long.class)).plusSeconds(12 * 3600));
    }

    static io.jsonwebtoken.Claims claims(Long inicio, String sid, Instant expira) {
        var b = Jwts.claims().subject("ana");
        if (inicio != null) {
            b.add(JwtService.INICIO_SESION, inicio);
        }
        if (sid != null) {
            b.add(JwtService.SESION, sid);
        }
        if (expira != null) {
            b.expiration(Date.from(expira));
        }
        return b.build();
    }

    @Test
    void noRenuevaSinDatosDeSesionNiPasadoElMaximo() {
        long ahora = Instant.now().getEpochSecond();
        Instant pronto = Instant.now().plusSeconds(60);
        assertThat(jwt.renovar(claims(null, "s", pronto), ana)).isEmpty();
        assertThat(jwt.renovar(claims(ahora, null, pronto), ana)).isEmpty();
        assertThat(jwt.renovar(claims(ahora, "s", null), ana)).isEmpty();
        assertThat(jwt.finDeSesion(claims(null, "s", pronto))).isEmpty();

        long haceTreceHoras = Instant.now().minusSeconds(13 * 3600).getEpochSecond();
        assertThat(jwt.renovar(claims(haceTreceHoras, "s", pronto), ana)).isEmpty();
    }

    @Test
    void elTokenRenovadoNoPasaDelMaximoYAlFinalYaNoSeRenueva() {
        // Sesion que empezo hace 11 horas y 50 minutos: el token nuevo dura solo hasta las 12 horas
        long inicio = Instant.now().minusSeconds(11 * 3600 + 50 * 60).getEpochSecond();
        Instant limite = Instant.ofEpochSecond(inicio).plusSeconds(12 * 3600);

        var renovado = jwt.renovar(claims(inicio, "s", Instant.now().plusSeconds(60)), ana).orElseThrow();

        assertThat(renovado.expiraEnSegundos()).isBetween(590L, 600L);
        var nuevo = jwt.validar(renovado.token()).orElseThrow();
        assertThat(nuevo.getExpiration().toInstant()).isBeforeOrEqualTo(limite);
        // Ese token ya llega al final de la sesion: no se puede alargar mas, hay que volver a ingresar
        assertThat(jwt.renovar(nuevo, ana)).isEmpty();
    }

    @Test
    void losTokensEmitidosAntesDelArranqueNoSirven() throws Exception {
        String anterior = Jwts.builder().issuer(JwtService.EMISOR).subject("ana")
                .issuedAt(Date.from(Instant.now().minusSeconds(120)))
                .expiration(Date.from(Instant.now().plusSeconds(600)))
                .signWith(Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8))).compact();
        assertThat(jwt.validar(anterior)).isEmpty();
        String sinFecha = Jwts.builder().issuer(JwtService.EMISOR).subject("ana")
                .expiration(Date.from(Instant.now().plusSeconds(600)))
                .signWith(Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8))).compact();
        assertThat(jwt.validar(sinFecha)).isEmpty();
    }
}
