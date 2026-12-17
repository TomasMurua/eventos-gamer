package com.duoc.seguridadcalidad.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos que la persona puede cambiar en su perfil. No trae usuario, correo ni rol: esos no se cambian desde aqui,
 * asi un campo extra en el JSON no sirve para subirse de rol.
 */
public record PerfilRequest(
        @NotBlank @Size(min = 2, max = 80)
        @Pattern(regexp = "^[\\p{L} .'-]+$", message = "solo puede tener letras, espacios, puntos, apóstrofos y guiones")
        String nombre,

        @Size(max = 255)
        @Pattern(regexp = "^[\\p{L}\\p{N} .,:'&+!-]*$", message = "solo puede tener letras, números, espacios y . , : ' & + ! -")
        String juegosInteres,

        @NotBlank @Size(max = 20)
        String avatar,

        boolean notifEventos,

        boolean notifComentarios) {
}
