package com.duoc.seguridadcalidad.api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.duoc.seguridadcalidad.api.model.Usuario;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    static final String SECRETO = "clave-de-pruebas-que-tiene-mas-de-32-bytes-de-largo";

    final JwtService jwt = new JwtService(SECRETO, 30);
    final Usuario ana = new Usuario("ana", "ana@correo.cl", "Ana", "hash", "USER");

    @Test
    void noArrancaSinUnSecretoLargo() {
        assertThatThrownBy(() -> new JwtService("corto", 30)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
        assertThatThrownBy(() -> new JwtService(null, 30)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new JwtService("", 30)).isInstanceOf(IllegalStateException.class);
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
        assertThat(new JwtService(SECRETO + "-otra", 30).validar(token)).isEmpty();
        // Vencido
        assertThat(jwt.validar(new JwtService(SECRETO, -1).generar(ana))).isEmpty();
        // Misma clave pero otro emisor
        String otroEmisor = Jwts.builder().issuer("otro").subject("ana").issuedAt(new Date())
                .signWith(Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8))).compact();
        assertThat(jwt.validar(otroEmisor)).isEmpty();
        // Sin firma (alg none)
        String sinFirma = Jwts.builder().issuer(JwtService.EMISOR).subject("admin").compact();
        assertThat(jwt.validar(sinFirma)).isEmpty();
    }
}
