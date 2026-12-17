package com.duoc.seguridadcalidad.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.AuthenticatedPrincipal;

class SesionUsuarioTest {

    private final SesionUsuario sesion = new SesionUsuario("ana", "Ana Rojas", "USER", "jwt-ana");

    @Test
    void exponeLosDatosDeLaCuentaYSuToken() {
        assertThat(sesion).isInstanceOf(AuthenticatedPrincipal.class);
        assertThat(sesion.getName()).isEqualTo("ana");
        assertThat(sesion.nombre()).isEqualTo("Ana Rojas");
        assertThat(sesion.rol()).isEqualTo("USER");
        assertThat(sesion.token()).isEqualTo("jwt-ana");
        assertThat(sesion.expiraEn()).isNull();
        java.time.Instant vence = java.time.Instant.parse("2026-12-17T22:30:00Z");
        assertThat(new SesionUsuario("ana", "Ana", "USER", "t", vence).expiraEn()).isEqualTo(vence);
        SesionUsuario conRenovacion = new SesionUsuario("ana", "Ana", "USER", "t", vence);
        assertThat(conRenovacion.renovable()).isTrue();
        SesionUsuario sin = conRenovacion.sinRenovacion();
        assertThat(sin.renovable()).isFalse();
        assertThat(sin.token()).isEqualTo("t");
        assertThat(sin.expiraEn()).isEqualTo(vence);
        assertThat(sin.getName()).isEqualTo("ana");
        assertThat(sin.nombre()).isEqualTo("Ana");
        assertThat(sin.rol()).isEqualTo("USER");
    }

    @Test
    void toStringNoIncluyeElTokenParaQueNoLlegueALosLogs() {
        assertThat(sesion.toString()).isEqualTo("ana").doesNotContain("jwt");
    }

    @Test
    void seSerializaConSuTokenParaGuardarseEnLaSesionHttp() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream salida = new ObjectOutputStream(bytes)) {
            salida.writeObject(sesion);
        }

        SesionUsuario copia;
        try (ObjectInputStream entrada = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            copia = (SesionUsuario) entrada.readObject();
        }

        assertThat(copia.getName()).isEqualTo("ana");
        assertThat(copia.nombre()).isEqualTo("Ana Rojas");
        assertThat(copia.rol()).isEqualTo("USER");
        assertThat(copia.token()).isEqualTo("jwt-ana");
    }
}
