package com.duoc.seguridadcalidad.api.dto;

import static com.duoc.seguridadcalidad.api.dto.Validacion.camposInvalidos;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class MarcaRequestTest {

    static MarcaRequest marca(String nombre, List<Long> eventos) {
        return new MarcaRequest(nombre, "Mensaje del aviso", "Periféricos", true, true, false, false, eventos);
    }

    @Test
    void aceptaUnaMarcaConEventos() {
        assertThat(camposInvalidos(marca("NeonByte", List.of(1L, 2L)))).isEmpty();
        assertThat(camposInvalidos(marca("NeonByte", null))).isEmpty();
    }

    @Test
    void rechazaTextosVaciosLargosYDemasiadosEventos() {
        List<Long> muchos = new ArrayList<>(LongStream.rangeClosed(1, 21).boxed().toList());
        assertThat(camposInvalidos(new MarcaRequest("", "x".repeat(161), "r".repeat(41), true, true, true, true,
                muchos))).containsExactlyInAnyOrder("marca", "mensaje", "rubro", "eventos");
        assertThat(camposInvalidos(marca("NeonByte", Arrays.asList(1L, null)))).isNotEmpty();
    }

    @Test
    void laEmpresaDuenaNoVieneEnElJson() {
        assertThat(MarcaRequest.class.getRecordComponents()).extracting(c -> c.getName())
                .doesNotContain("empresa", "empresaId", "id");
    }
}
