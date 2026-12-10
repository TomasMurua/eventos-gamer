package com.duoc.seguridadcalidad.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Contrasena nueva que un administrador asigna a una cuenta. */
public record CambioClaveRequest(@NotBlank @Size(min = 10, max = 64) String password) {
}
