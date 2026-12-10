package com.duoc.seguridadcalidad.api.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.duoc.seguridadcalidad.api.security.LimiteFrecuenciaTest.RelojMovil;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class IntentosLoginTest {

    final RelojMovil reloj = new RelojMovil();
    final IntentosLogin intentos = new IntentosLogin(3, 5, Duration.ofMinutes(15), reloj);

    @Test
    void bloqueaLaCuentaSoloDesdeLaIpQueFallo() {
        for (int i = 0; i < 3; i++) {
            assertThat(intentos.bloqueado("ana", "1.1.1.1")).isFalse();
            intentos.registrarFallo("ana", "1.1.1.1");
        }
        assertThat(intentos.bloqueado("ana", "1.1.1.1")).isTrue();
        // Mayusculas y espacios cuentan como la misma cuenta
        assertThat(intentos.bloqueado("  ANA ", "1.1.1.1")).isTrue();
        assertThat(intentos.bloqueado("ana", "2.2.2.2")).isFalse();
        assertThat(intentos.bloqueado("diego", "1.1.1.1")).isFalse();
    }

    @Test
    void elBloqueoTerminaCuandoPasaElTiempo() {
        for (int i = 0; i < 3; i++) {
            intentos.registrarFallo("ana", "1.1.1.1");
        }
        reloj.ahora = reloj.ahora.plus(Duration.ofMinutes(14));
        assertThat(intentos.bloqueado("ana", "1.1.1.1")).isTrue();
        reloj.ahora = reloj.ahora.plus(Duration.ofMinutes(2));
        assertThat(intentos.bloqueado("ana", "1.1.1.1")).isFalse();
        // El contador se reinicio: un fallo mas no vuelve a bloquear
        intentos.registrarFallo("ana", "1.1.1.1");
        assertThat(intentos.bloqueado("ana", "1.1.1.1")).isFalse();
    }

    @Test
    void bloqueaLaIpQuePruebaMuchasCuentas() {
        for (int i = 0; i < 5; i++) {
            intentos.registrarFallo("cuenta" + i, "3.3.3.3");
        }
        assertThat(intentos.bloqueado("otra", "3.3.3.3")).isTrue();
        assertThat(intentos.bloqueado("otra", "4.4.4.4")).isFalse();
    }

    @Test
    void unLoginExitosoLimpiaSoloElContadorDeEsaCuenta() {
        intentos.registrarFallo("ana", "1.1.1.1");
        intentos.registrarFallo("ana", "1.1.1.1");
        intentos.registrarExito("ana", "1.1.1.1");
        intentos.registrarFallo("ana", "1.1.1.1");
        intentos.registrarFallo("ana", "1.1.1.1");
        assertThat(intentos.bloqueado("ana", "1.1.1.1")).isFalse();
        // Pero los fallos por IP siguen contando (4 hasta ahora, el maximo es 5)
        intentos.registrarFallo("diego", "1.1.1.1");
        assertThat(intentos.bloqueado("nadie", "1.1.1.1")).isTrue();
    }

    @Test
    void normalizaElTextoComoLaBaseDeDatos() {
        assertThat(IntentosLogin.normalizar("  Ana@Correo.CL ")).isEqualTo("ana@correo.cl");
        assertThat(IntentosLogin.normalizar(null)).isEmpty();
        // El constructor que usa Spring toma los minutos del bloqueo
        IntentosLogin porDefecto = new IntentosLogin(1, 1, 15);
        porDefecto.registrarFallo("x", "9.9.9.9");
        assertThat(porDefecto.bloqueado("x", "9.9.9.9")).isTrue();
    }
}
