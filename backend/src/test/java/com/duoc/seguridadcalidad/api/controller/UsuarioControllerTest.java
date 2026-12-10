package com.duoc.seguridadcalidad.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.api.dto.UsuarioDto;
import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;
import java.security.Principal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class UsuarioControllerTest {

    @Mock
    UsuarioRepository usuarios;

    @InjectMocks
    UsuarioController controller;

    Principal principal(String nombre) {
        return () -> nombre;
    }

    @Test
    void devuelveLosDatosDelDuenoDelToken() {
        when(usuarios.findByUsername("ana"))
                .thenReturn(Optional.of(new Usuario("ana", "ana@correo.cl", "Ana", "hash", "USER")));

        UsuarioDto yo = controller.yo(principal("ana"));

        assertThat(yo.username()).isEqualTo("ana");
        assertThat(yo.email()).isEqualTo("ana@correo.cl");
        assertThat(yo.rol()).isEqualTo("USER");
    }

    @Test
    void usuarioBorradoDevuelve404() {
        when(usuarios.findByUsername("fantasma")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> controller.yo(principal("fantasma")))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("404");
    }
}
