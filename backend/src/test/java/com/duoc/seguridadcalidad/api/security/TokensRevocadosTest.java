package com.duoc.seguridadcalidad.api.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class TokensRevocadosTest {

    final AtomicReference<Instant> ahora = new AtomicReference<>(Instant.parse("2026-12-17T20:00:00Z"));
    final TokensRevocados revocados = new TokensRevocados(new Clock() {
        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return ahora.get();
        }
    });

    void avanzar(long segundos) {
        ahora.set(ahora.get().plusSeconds(segundos));
    }

    @Test
    void elTokenRenovadoSirveTreintaSegundosYNoSeRenuevaDosVeces() {
        Instant expira = ahora.get().plusSeconds(600);
        assertThat(revocados.marcarRenovado("jti-1", expira)).isTrue();
        // Las peticiones que ya iban con el token anterior no fallan
        assertThat(revocados.revocado("jti-1", "sid-1")).isFalse();
        // Pero el mismo token no se puede usar para renovar otra vez
        assertThat(revocados.marcarRenovado("jti-1", expira)).isFalse();
        avanzar(TokensRevocados.GRACIA.toSeconds());
        assertThat(revocados.revocado("jti-1", "sid-1")).isTrue();
    }

    @Test
    void alSalirElTokenYSuSesionQuedanRevocadosDeInmediato() {
        revocados.revocar("jti-2", ahora.get().plusSeconds(600));
        revocados.revocarSesion("sid-2", ahora.get().plusSeconds(3600));
        assertThat(revocados.revocado("jti-2", null)).isTrue();
        // Cualquier otro token de la misma sesion tambien queda fuera
        assertThat(revocados.revocado("jti-otro", "sid-2")).isTrue();
        assertThat(revocados.revocado("jti-otro", "sid-3")).isFalse();
        assertThat(revocados.revocado(null, null)).isFalse();
        revocados.revocarSesion(null, ahora.get());
        assertThat(revocados.cantidad()).isEqualTo(2);
    }

    @Test
    void lasEntradasVencidasSeBorran() {
        revocados.revocar("viejo", ahora.get().plusSeconds(60));
        revocados.revocarSesion("sesion-vieja", ahora.get().plusSeconds(60));
        assertThat(revocados.cantidad()).isEqualTo(2);

        // Pasaron 31 minutos: el token y la sesion ya expiraron por si mismos y sus entradas sobran
        avanzar(31 * 60);
        revocados.revocar("nuevo", ahora.get().plusSeconds(1800));

        assertThat(revocados.cantidad()).isEqualTo(1);
        assertThat(revocados.revocado("viejo", "sesion-vieja")).isFalse();
        assertThat(revocados.revocado("nuevo", null)).isTrue();
    }

    @Test
    void elConstructorPublicoUsaElRelojDelSistema() {
        TokensRevocados real = new TokensRevocados();
        real.revocar("x", Instant.now().plusSeconds(60));
        assertThat(real.revocado("x", null)).isTrue();
    }
}
