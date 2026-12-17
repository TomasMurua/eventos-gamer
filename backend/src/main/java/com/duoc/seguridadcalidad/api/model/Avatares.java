package com.duoc.seguridadcalidad.api.model;

import java.util.List;

/**
 * Avatares que se pueden elegir en el perfil. Son imagenes del propio sitio: la persona elige uno de la lista y no
 * sube archivos, asi el perfil no abre otra puerta para subir contenido.
 */
public final class Avatares {

    public static final String POR_DEFECTO = "control";

    public static final List<String> DISPONIBLES = List.of("control", "corona", "nave", "pixel", "dado", "espada",
            "fantasma", "trofeo");

    private Avatares() {
    }

    public static boolean valido(String avatar) {
        return avatar != null && DISPONIBLES.contains(avatar);
    }
}
