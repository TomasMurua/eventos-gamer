package com.duoc.seguridadcalidad.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Marca que crea o edita una cuenta de empresa: textos del aviso, secciones del sitio donde se muestra y eventos en
 * los que va a estar presente (hasta 20). La empresa duena se toma del token, nunca de este JSON.
 */
public record MarcaRequest(
        @NotBlank @Size(max = 60) String marca,
        @NotBlank @Size(max = 160) String mensaje,
        @NotBlank @Size(max = 40) String rubro,
        boolean activo,
        boolean enInicio,
        boolean enBusqueda,
        boolean enEventos,
        @Size(max = 20) List<@NotNull Long> eventos) {
}
