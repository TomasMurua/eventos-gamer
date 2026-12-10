package com.duoc.seguridadcalidad.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RechazoBackendExceptionTest {

    @Test
    void guardaElStatusElMensajeYLosErroresDeCadaCampo() {
        RechazoBackendException e = new RechazoBackendException(409, "El correo ya está registrado",
                Map.of("email", "Ya existe una cuenta con ese correo"));

        assertThat(e.getStatus()).isEqualTo(409);
        assertThat(e.getMessage()).isEqualTo("El correo ya está registrado");
        assertThat(e.getErrores()).containsExactly(Map.entry("email", "Ya existe una cuenta con ese correo"));
        assertThat(e).isInstanceOf(RuntimeException.class);
    }

    @Test
    void sinErroresDeCampoDevuelveUnMapaVacio() {
        RechazoBackendException e = new RechazoBackendException(429, "Espera un momento", null);

        assertThat(e.getErrores()).isNotNull().isEmpty();
    }

    @Test
    void losErroresSonUnaCopiaQueNoSePuedeModificar() {
        Map<String, String> original = new HashMap<>(Map.of("password", "Muy corta"));
        RechazoBackendException e = new RechazoBackendException(400, "Hay datos inválidos", original);

        original.put("rol", "Agregado después");

        assertThat(e.getErrores()).containsOnlyKeys("password");
        assertThatThrownBy(() -> e.getErrores().put("rol", "x")).isInstanceOf(UnsupportedOperationException.class);
    }
}
