package com.duoc.seguridadcalidad.api.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class TokensRevocadosTest {

    @Test
    void unTokenSeRevocaUnaSolaVez() {
        TokensRevocados revocados = new TokensRevocados();
        Instant expira = Instant.now().plusSeconds(600);
        assertThat(revocados.revocado("jti-1")).isFalse();
        assertThat(revocados.revocar("jti-1", expira)).isTrue();
        assertThat(revocados.revocado("jti-1")).isTrue();
        // El segundo intento (por ejemplo, una segunda renovacion con el mismo token) se detecta
        assertThat(revocados.revocar("jti-1", expira)).isFalse();
        assertThat(revocados.revocado(null)).isFalse();
    }

    @Test
    void lasEntradasVencidasSeBorran() {
        AtomicReference<Instant> ahora = new AtomicReference<>(Instant.parse("2026-12-17T20:00:00Z"));
        Clock reloj = new Clock() {
            @Override
            public ZoneOffset getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(java.time.ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return ahora.get();
            }
        };
        TokensRevocados revocados = new TokensRevocados(reloj);
        revocados.revocar("viejo", ahora.get().plusSeconds(60));
        assertThat(revocados.cantidad()).isEqualTo(1);

        // Pasaron 31 minutos: el token viejo ya expiro por si mismo y su entrada sobra
        ahora.set(ahora.get().plusSeconds(31 * 60));
        revocados.revocar("nuevo", ahora.get().plusSeconds(1800));

        assertThat(revocados.cantidad()).isEqualTo(1);
        assertThat(revocados.revocado("viejo")).isFalse();
        assertThat(revocados.revocado("nuevo")).isTrue();
    }
}
