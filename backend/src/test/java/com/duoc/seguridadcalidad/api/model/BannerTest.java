package com.duoc.seguridadcalidad.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class BannerTest {

    Usuario empresa(long id) {
        Usuario u = new Usuario("empresa" + id, "e" + id + "@correo.cl", "Empresa", "hash", "EMPRESA");
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    @Test
    void exponeLosDatosQueCargaJpa() {
        // Los avisos del equipo de LJCS se cargan desde la base de datos: JPA llena los campos
        Banner b = new Banner();
        ReflectionTestUtils.setField(b, "marca", "NeonByte");
        ReflectionTestUtils.setField(b, "mensaje", "Perifericos para ganar");
        ReflectionTestUtils.setField(b, "rubro", "Perifericos");
        ReflectionTestUtils.setField(b, "activo", true);
        assertThat(b.getMarca()).isEqualTo("NeonByte");
        assertThat(b.getMensaje()).isEqualTo("Perifericos para ganar");
        assertThat(b.getRubro()).isEqualTo("Perifericos");
        assertThat(b.isActivo()).isTrue();
        assertThat(b.getEmpresa()).isNull();
        assertThat(b.esDe(empresa(1))).isFalse();
    }

    @Test
    void laEmpresaActualizaSuMarcaYSusEventos() {
        Usuario duena = empresa(1);
        LocalDateTime ahora = LocalDateTime.now();
        Banner b = new Banner(duena, ahora);
        Evento e1 = new Evento("A", "J", "Torneo", Modalidad.ONLINE, "Chile", null, ahora.plusDays(1), null,
                "https://x.cl", "Org", "R", "D", "Req", "Ins", null, null, ahora);
        Evento e2 = new Evento("B", "J", "Torneo", Modalidad.ONLINE, "Chile", null, ahora.plusDays(2), null,
                "https://x.cl", "Org", "R", "D", "Req", "Ins", null, null, ahora);

        b.actualizar("NeonByte", "Mensaje", "Rubro", true, true, true, false, Set.of(e1, e2));
        assertThat(b.getEventos()).containsExactlyInAnyOrder(e1, e2);
        b.actualizar("NeonByte Pro", "Otro", "Audio", false, false, false, true, Set.of(e2));

        assertThat(b.getMarca()).isEqualTo("NeonByte Pro");
        assertThat(b.getMensaje()).isEqualTo("Otro");
        assertThat(b.getRubro()).isEqualTo("Audio");
        assertThat(b.isActivo()).isFalse();
        assertThat(b.isEnInicio()).isFalse();
        assertThat(b.isEnBusqueda()).isFalse();
        assertThat(b.isEnEventos()).isTrue();
        assertThat(b.getEventos()).containsExactly(e2);
        assertThat(b.getCreadoEn()).isEqualTo(ahora);
        assertThat(b.getEmpresa()).isSameAs(duena);
        assertThat(b.getId()).isNull();
        assertThat(b.esDe(duena)).isTrue();
        assertThat(b.esDe(empresa(2))).isFalse();
        assertThat(b.esDe(null)).isFalse();
    }
}
