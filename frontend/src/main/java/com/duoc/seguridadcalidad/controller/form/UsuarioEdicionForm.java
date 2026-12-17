package com.duoc.seguridadcalidad.controller.form;

import com.duoc.seguridadcalidad.backend.Dtos.UsuarioAdmin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.LinkedHashMap;
import java.util.Map;

/** Datos de una cuenta que un administrador puede cambiar. El nombre de usuario queda fijo. */
public class UsuarioEdicionForm {

    @NotBlank(message = "Escribe el nombre completo")
    @Size(min = 2, max = 80, message = "El nombre debe tener entre 2 y 80 caracteres")
    @Pattern(regexp = "^[\\p{L} .'-]*$", message = "El nombre solo puede tener letras, espacios, puntos y guiones")
    private String nombre;

    @NotBlank(message = "Escribe el correo")
    @Email(message = "El correo no es válido")
    @Size(max = 120, message = "El correo admite hasta 120 caracteres")
    private String email;

    @NotBlank(message = "Elige un rol")
    @Pattern(regexp = "^(USER|ADMIN|EMPRESA)$", message = "El rol debe ser Usuario, Empresa o Administrador")
    private String rol;

    private boolean activo;

    /** Version de la cuenta cuando se abrio el formulario: si otra persona la cambio despues, la API responde 409. */
    private long version;

    public static UsuarioEdicionForm de(UsuarioAdmin u) {
        UsuarioEdicionForm f = new UsuarioEdicionForm();
        f.tomar(u);
        return f;
    }

    /** Reemplaza lo escrito por los datos y la version actuales de la cuenta. */
    public void tomar(UsuarioAdmin u) {
        nombre = u.nombre();
        email = u.email();
        rol = u.rol();
        activo = u.activo();
        version = u.version();
    }

    public Map<String, Object> paraApi() {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("nombre", nombre);
        datos.put("email", email);
        datos.put("rol", rol);
        datos.put("activo", activo);
        datos.put("version", version);
        return datos;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public long getVersion() {
        return version;
    }

    public void setVersion(long version) {
        this.version = version;
    }
}
