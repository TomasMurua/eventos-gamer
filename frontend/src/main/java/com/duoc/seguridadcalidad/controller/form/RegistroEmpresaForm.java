package com.duoc.seguridadcalidad.controller.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Formulario de registro de empresas. El rol EMPRESA lo asigna la API, no este formulario. */
public class RegistroEmpresaForm extends CuentaForm {

    @NotBlank(message = "Escribe el nombre de la empresa")
    @Size(min = 2, max = 80, message = "El nombre debe tener entre 2 y 80 caracteres")
    @Pattern(regexp = "^[\\p{L}\\p{N} .,&'-]*$", message = "Usa letras, números, espacios y . , & ' -")
    private String nombre;

    @Override
    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }
}
