package com.duoc.seguridadcalidad.controller.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.LinkedHashMap;
import java.util.Map;

/** Cuenta nueva creada por un administrador (persona, empresa o administrador): los datos del registro mas el rol. */
public class UsuarioNuevoForm extends CuentaForm {

    @NotBlank(message = "Escribe el nombre")
    @Size(min = 2, max = 80, message = "El nombre debe tener entre 2 y 80 caracteres")
    @Pattern(regexp = Nombres.CUENTA, message = Nombres.MENSAJE_CUENTA)
    private String nombre;

    @NotBlank(message = "Elige un rol")
    @Pattern(regexp = "^(USER|ADMIN|EMPRESA)$", message = "El rol debe ser Usuario, Empresa o Administrador")
    private String rol = "USER";

    @Override
    public Map<String, String> paraApi() {
        Map<String, String> datos = new LinkedHashMap<>(super.paraApi());
        datos.put("rol", rol);
        return datos;
    }

    @Override
    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }
}
