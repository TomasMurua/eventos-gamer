package com.duoc.seguridadcalidad.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Cambios que un administrador puede hacer a una cuenta. El nombre de usuario no se cambia. */
public record ActualizarUsuarioRequest(
        @NotBlank @Size(min = 2, max = 80)
        @Pattern(regexp = "^[\\p{L} .'-]+$", message = "solo puede tener letras, espacios, puntos, apóstrofos y guiones")
        String nombre,

        @NotBlank @Email @Size(max = 120)
        String email,

        @NotBlank @Pattern(regexp = "^(USER|ADMIN|EMPRESA)$", message = "debe ser USER, ADMIN o EMPRESA")
        String rol,

        @NotNull
        Boolean activo,

        /** Version de la cuenta que vio el administrador al abrir el formulario (bloqueo optimista). */
        @NotNull
        Long version) {
}
