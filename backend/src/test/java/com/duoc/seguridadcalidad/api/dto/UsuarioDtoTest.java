package com.duoc.seguridadcalidad.api.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.duoc.seguridadcalidad.api.model.Usuario;
import org.junit.jupiter.api.Test;

class UsuarioDtoTest {

    @Test
    void copiaElPerfilSinElHash() {
        Usuario u = new Usuario("ana", "ana@correo.cl", "Ana Rojas", "hash-secreto", "USER");
        UsuarioDto dto = UsuarioDto.de(u);
        assertThat(dto).isEqualTo(new UsuarioDto("ana", "ana@correo.cl", "Ana Rojas", "USER", null, "control", true, true));
        assertThat(dto.toString()).doesNotContain("hash-secreto");
    }
}
