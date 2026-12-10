package com.duoc.seguridadcalidad.api.dto;

import com.duoc.seguridadcalidad.api.model.Usuario;
import java.time.LocalDateTime;

/** Cuenta vista desde el panel de administracion. Nunca incluye el hash de la contrasena. */
public record UsuarioAdminDto(Long id, String username, String email, String nombre, String rol, boolean activo,
                              LocalDateTime creadoEn, long version) {

    public static UsuarioAdminDto de(Usuario u) {
        return new UsuarioAdminDto(u.getId(), u.getUsername(), u.getEmail(), u.getNombre(), u.getRol(), u.isActivo(),
                u.getCreadoEn(), u.getVersion());
    }
}
