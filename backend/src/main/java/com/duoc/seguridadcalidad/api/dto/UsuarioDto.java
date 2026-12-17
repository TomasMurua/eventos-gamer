package com.duoc.seguridadcalidad.api.dto;

import com.duoc.seguridadcalidad.api.model.Usuario;

/** Perfil del usuario dueno del token: datos de la cuenta, avatar y avisos elegidos. */
public record UsuarioDto(String username, String email, String nombre, String rol, String juegosInteres,
                         String avatar, boolean notifEventos, boolean notifComentarios) {

    public static UsuarioDto de(Usuario u) {
        return new UsuarioDto(u.getUsername(), u.getEmail(), u.getNombre(), u.getRol(), u.getJuegosInteres(),
                u.getAvatar(), u.isNotifEventos(), u.isNotifComentarios());
    }
}
