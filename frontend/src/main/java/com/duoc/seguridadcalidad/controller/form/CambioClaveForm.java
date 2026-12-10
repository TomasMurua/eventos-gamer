package com.duoc.seguridadcalidad.controller.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Contrasena nueva que un administrador asigna a una cuenta. */
public class CambioClaveForm {

    @NotBlank(message = "Escribe la contraseña nueva")
    @Size(min = 10, max = 64, message = "La contraseña debe tener entre 10 y 64 caracteres")
    private String password;

    @NotBlank(message = "Repite la contraseña")
    private String confirmacion;

    public boolean coinciden() {
        return password != null && password.equals(confirmacion);
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getConfirmacion() {
        return confirmacion;
    }

    public void setConfirmacion(String confirmacion) {
        this.confirmacion = confirmacion;
    }
}
