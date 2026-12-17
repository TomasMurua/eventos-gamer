package com.duoc.seguridadcalidad.controller.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.util.LinkedHashMap;
import java.util.Map;

/** Cuenta nueva creada por un administrador: los datos del registro mas el rol. */
public class UsuarioNuevoForm extends RegistroForm {

    @NotBlank(message = "Elige un rol")
    @Pattern(regexp = "^(USER|ADMIN|EMPRESA)$", message = "El rol debe ser Usuario, Empresa o Administrador")
    private String rol = "USER";

    @Override
    public Map<String, String> paraApi() {
        Map<String, String> datos = new LinkedHashMap<>(super.paraApi());
        datos.put("rol", rol);
        return datos;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }
}
