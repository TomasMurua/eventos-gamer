package com.duoc.seguridadcalidad.security;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import org.springframework.security.core.AuthenticatedPrincipal;

/**
 * Usuario autenticado, guardado en la sesion HTTP de cada persona junto con su token JWT y la hora en que vence.
 * Asi cada sesion usa solo su propio token para llamar a las API privadas del backend, y el token nunca llega al
 * navegador.
 */
public final class SesionUsuario implements AuthenticatedPrincipal, Serializable {

    @Serial
    private static final long serialVersionUID = 3L;

    private final String username;
    private final String nombre;
    private final String rol;
    private final String token;
    private final Instant expiraEn;
    private final boolean renovable;

    public SesionUsuario(String username, String nombre, String rol, String token, Instant expiraEn) {
        this(username, nombre, rol, token, expiraEn, true);
    }

    private SesionUsuario(String username, String nombre, String rol, String token, Instant expiraEn,
                          boolean renovable) {
        this.username = username;
        this.nombre = nombre;
        this.rol = rol;
        this.token = token;
        this.expiraEn = expiraEn;
        this.renovable = renovable;
    }

    /** Sesion sin hora de vencimiento conocida: su token no se renueva. */
    public SesionUsuario(String username, String nombre, String rol, String token) {
        this(username, nombre, rol, token, null);
    }

    @Override
    public String getName() {
        return username;
    }

    public String nombre() {
        return nombre;
    }

    public String rol() {
        return rol;
    }

    public String token() {
        return token;
    }

    public Instant expiraEn() {
        return expiraEn;
    }

    /** false cuando el backend ya no renueva este token (por ejemplo, al final de las 12 horas de sesion). */
    public boolean renovable() {
        return renovable;
    }

    /** La misma sesion, que sigue con su token hasta que venza sin volver a pedir uno nuevo. */
    public SesionUsuario sinRenovacion() {
        return new SesionUsuario(username, nombre, rol, token, expiraEn, false);
    }

    /** No incluye el token, para que nunca termine en un log. */
    @Override
    public String toString() {
        return username;
    }
}
