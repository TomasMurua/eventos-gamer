package com.duoc.seguridadcalidad.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.api.dto.MarcaDto;
import com.duoc.seguridadcalidad.api.dto.MarcaRequest;
import com.duoc.seguridadcalidad.api.service.EmpresaService;
import java.security.Principal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EmpresaControllerTest {

    @Mock
    EmpresaService empresas;

    @InjectMocks
    EmpresaController controller;

    final Principal neon = () -> "neonbyte";
    final MarcaDto marca = new MarcaDto(1L, "NeonByte", "Mensaje", "Rubro", true, true, false, false, List.of());
    final MarcaRequest req = new MarcaRequest("NeonByte", "Mensaje", "Rubro", true, true, false, false, List.of());

    @Test
    void delegaEnElServicioConLaEmpresaDelToken() {
        when(empresas.marcas("neonbyte")).thenReturn(List.of(marca));
        when(empresas.marca("neonbyte", 1L)).thenReturn(marca);
        when(empresas.crear("neonbyte", req)).thenReturn(marca);
        when(empresas.actualizar("neonbyte", 1L, req)).thenReturn(marca);

        assertThat(controller.marcas(neon)).containsExactly(marca);
        assertThat(controller.marca(1L, neon)).isSameAs(marca);
        assertThat(controller.crear(req, neon)).isSameAs(marca);
        assertThat(controller.actualizar(1L, req, neon)).isSameAs(marca);
        controller.eliminar(1L, neon);
        verify(empresas).eliminar("neonbyte", 1L);
    }
}
