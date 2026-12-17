package com.duoc.seguridadcalidad.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Registro de una cuenta de empresa. Igual que el registro de personas, no trae rol: el servidor la crea siempre con
 * rol EMPRESA. El nombre admite numeros y signos comunes en razones sociales (S.A., &).
 */
public record RegistroEmpresaRequest(
        @NotBlank @Size(min = 2, max = 80)
        @Pattern(regexp = "^[\\p{L}\\p{N} .,&'-]+$", message = "solo puede tener letras, números, espacios y . , & ' -")
        String nombre,

        @NotBlank @Size(min = 3, max = 40)
        @Pattern(regexp = "^[a-zA-Z0-9_.-]+$", message = "solo puede tener letras sin tilde, números, punto, guion y guion bajo")
        String username,

        @NotBlank @Email @Size(max = 120)
        String email,

        @NotBlank @Size(min = 10, max = 64)
        String password) {
}
