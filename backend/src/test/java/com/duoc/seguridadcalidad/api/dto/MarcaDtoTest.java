package com.duoc.seguridadcalidad.api.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.duoc.seguridadcalidad.api.model.Banner;
import com.duoc.seguridadcalidad.api.model.Evento;
import com.duoc.seguridadcalidad.api.model.Modalidad;
import com.duoc.seguridadcalidad.api.model.Usuario;
import java.time.LocalDateTime;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class MarcaDtoTest {

    @Test
    void copiaLaMarcaSusSeccionesYSusEventos() {
        Usuario empresa = new Usuario("neonbyte", "m@neon.cl", "NeonByte", "hash", "EMPRESA");
        Evento feria = new Evento("Feria Retro", "Super Mario World", "Retro", Modalidad.PRESENCIAL, "Chile",
                "La Serena", LocalDateTime.of(2026, 12, 19, 11, 0), "Plaza", null, "Club", "Resumen", "Desc", "Req",
                "Insc", null, null, LocalDateTime.now());
        ReflectionTestUtils.setField(feria, "id", 6L);
        Banner b = new Banner(empresa, LocalDateTime.now());
        ReflectionTestUtils.setField(b, "id", 3L);
        b.actualizar("NeonByte", "Periféricos", "Tecnología", true, true, false, true, Set.of(feria));

        MarcaDto dto = MarcaDto.de(b);

        assertThat(dto.id()).isEqualTo(3L);
        assertThat(dto.marca()).isEqualTo("NeonByte");
        assertThat(dto.activo()).isTrue();
        assertThat(dto.enInicio()).isTrue();
        assertThat(dto.enBusqueda()).isFalse();
        assertThat(dto.enEventos()).isTrue();
        assertThat(dto.eventos()).containsExactly(new MarcaDto.EventoRef(6L, "Feria Retro", feria.getFechaHora()));
    }
}
