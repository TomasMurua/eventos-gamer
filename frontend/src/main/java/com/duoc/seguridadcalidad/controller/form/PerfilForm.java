package com.duoc.seguridadcalidad.controller.form;

import com.duoc.seguridadcalidad.backend.Dtos.Usuario;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Formulario del perfil: nombre visible, juegos de interes, avatar y opciones de aviso. La API valida de nuevo. */
public class PerfilForm {

    /** Avatares del sitio (id y nombre que se muestra). Deben coincidir con la lista de la API. */
    public static final Map<String, String> AVATARES = avatares();

    @NotBlank(message = "Escribe tu nombre")
    @Size(min = 2, max = 80, message = "El nombre debe tener entre 2 y 80 caracteres")
    @Pattern(regexp = "^[\\p{L} .'-]*$", message = "El nombre solo puede tener letras, espacios, puntos y guiones")
    private String nombre;

    @Size(max = 255, message = "Hasta 255 caracteres")
    @Pattern(regexp = "^[\\p{L}\\p{N} .,:'&+!-]*$", message = "Usa letras, números, espacios y . , : ' & + ! -")
    private String juegosInteres;

    @NotBlank(message = "Elige un avatar")
    private String avatar = "control";

    private boolean notifEventos;

    private boolean notifComentarios;

    /** Formulario con los datos actuales del perfil. */
    public static PerfilForm de(Usuario u) {
        PerfilForm f = new PerfilForm();
        f.nombre = u.nombre();
        f.juegosInteres = u.juegosInteres();
        f.avatar = u.avatar();
        f.notifEventos = u.notifEventos();
        f.notifComentarios = u.notifComentarios();
        return f;
    }

    public boolean avatarValido() {
        return AVATARES.containsKey(avatar);
    }

    public Map<String, Object> paraApi() {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("nombre", nombre);
        datos.put("juegosInteres", juegosInteres);
        datos.put("avatar", avatar);
        datos.put("notifEventos", notifEventos);
        datos.put("notifComentarios", notifComentarios);
        return datos;
    }

    private static Map<String, String> avatares() {
        Map<String, String> mapa = new LinkedHashMap<>();
        for (String id : List.of("control", "corona", "nave", "pixel", "dado", "espada", "fantasma", "trofeo")) {
            mapa.put(id, Character.toUpperCase(id.charAt(0)) + id.substring(1));
        }
        return Collections.unmodifiableMap(mapa);
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getJuegosInteres() {
        return juegosInteres;
    }

    public void setJuegosInteres(String juegosInteres) {
        this.juegosInteres = juegosInteres;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public boolean isNotifEventos() {
        return notifEventos;
    }

    public void setNotifEventos(boolean notifEventos) {
        this.notifEventos = notifEventos;
    }

    public boolean isNotifComentarios() {
        return notifComentarios;
    }

    public void setNotifComentarios(boolean notifComentarios) {
        this.notifComentarios = notifComentarios;
    }
}
