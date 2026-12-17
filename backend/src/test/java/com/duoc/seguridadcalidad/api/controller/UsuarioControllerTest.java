package com.duoc.seguridadcalidad.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.api.dto.AvisoDto;
import com.duoc.seguridadcalidad.api.dto.PerfilRequest;
import com.duoc.seguridadcalidad.api.dto.UsuarioDto;
import com.duoc.seguridadcalidad.api.service.PerfilService;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UsuarioControllerTest {

    @Mock
    PerfilService perfiles;

    @InjectMocks
    UsuarioController controller;

    final Principal ana = () -> "ana";
    final UsuarioDto perfil = new UsuarioDto("ana", "ana@correo.cl", "Ana", "USER", "Celeste", "corona", true, false);

    @Test
    void usaSiempreElUsuarioDelToken() {
        when(perfiles.perfil("ana")).thenReturn(perfil);
        PerfilRequest cambio = new PerfilRequest("Ana", "Celeste", "corona", true, false);
        when(perfiles.actualizar("ana", cambio)).thenReturn(perfil);
        AvisoDto aviso = new AvisoDto("EVENTO", "Próximo evento de Celeste", 9L, "Maratón", LocalDateTime.now());
        when(perfiles.avisos("ana")).thenReturn(List.of(aviso));

        assertThat(controller.yo(ana)).isSameAs(perfil);
        assertThat(controller.actualizar(cambio, ana)).isSameAs(perfil);
        assertThat(controller.avisos(ana)).containsExactly(aviso);
    }
}
