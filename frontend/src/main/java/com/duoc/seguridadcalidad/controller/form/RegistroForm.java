package com.duoc.seguridadcalidad.controller.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Formulario de registro de personas. Las mismas reglas se vuelven a validar en la API. */
public class RegistroForm extends CuentaForm {

    @NotBlank(message = "Escribe tu nombre completo")
    @Size(min = 2, max = 80, message = "El nombre debe tener entre 2 y 80 caracteres")
    @Pattern(regexp = "^[\\p{L} .'-]*$", message = "El nombre solo puede tener letras, espacios, puntos y guiones")
    private String nombre;

    @Override
    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }
}
