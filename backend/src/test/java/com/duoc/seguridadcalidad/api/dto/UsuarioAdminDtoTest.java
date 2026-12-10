package com.duoc.seguridadcalidad.api.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.duoc.seguridadcalidad.api.model.Usuario;
import org.junit.jupiter.api.Test;

class UsuarioAdminDtoTest {

    @Test
    void copiaLosDatosSinElHash() {
        Usuario u = new Usuario("diego", "diego@correo.cl", "Diego", "hash-secreto", "ADMIN");
        u.setActivo(false);

        UsuarioAdminDto dto = UsuarioAdminDto.de(u);

        assertThat(dto.username()).isEqualTo("diego");
        assertThat(dto.email()).isEqualTo("diego@correo.cl");
        assertThat(dto.rol()).isEqualTo("ADMIN");
        assertThat(dto.activo()).isFalse();
        assertThat(dto.creadoEn()).isEqualTo(u.getCreadoEn());
        assertThat(dto.toString()).doesNotContain("hash-secreto");
    }
}
