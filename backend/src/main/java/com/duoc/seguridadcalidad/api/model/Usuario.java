package com.duoc.seguridadcalidad.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String username;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(nullable = false, length = 20)
    private String rol;

    @Column(name = "juegos_interes")
    private String juegosInteres;

    /** Avatar elegido de la lista fija del sitio (ver {@link Avatares}). */
    @Column(nullable = false, length = 20)
    private String avatar = Avatares.POR_DEFECTO;

    /** Avisos al entrar al perfil: eventos nuevos de los juegos de interes. */
    @Column(name = "notif_eventos", nullable = false)
    private boolean notifEventos = true;

    /** Avisos al entrar al perfil: comentarios nuevos en los eventos que publico. */
    @Column(name = "notif_comentarios", nullable = false)
    private boolean notifComentarios = true;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime creadoEn;

    /** Hora del ultimo cambio de contrasena: los tokens emitidos antes ya no se aceptan. */
    @Column(name = "clave_cambiada_en")
    private LocalDateTime claveCambiadaEn;

    /**
     * Bloqueo optimista: sube con cada cambio. El panel de administracion envia la version que vio, y si otra
     * persona cambio la cuenta entretanto, la API responde 409 en vez de pisar ese cambio con datos viejos.
     */
    @Version
    @Column(nullable = false)
    private long version;

    protected Usuario() {
    }

    public Usuario(String username, String email, String nombre, String passwordHash, String rol) {
        this.username = username;
        this.email = email;
        this.nombre = nombre;
        this.passwordHash = passwordHash;
        this.rol = rol;
        this.creadoEn = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getNombre() {
        return nombre;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    /**
     * Cambia la contrasena y deja anotada la hora (en UTC, para que el cambio de horario no la vuelva ambigua),
     * para invalidar los tokens que ya estaban emitidos. El JWT
     * guarda la hora de emision en segundos enteros, asi que la hora del cambio se redondea al segundo siguiente:
     * un token emitido en el mismo segundo del cambio, aunque sea antes, queda rechazado. El costo es que quien
     * ingrese con la clave nueva en ese mismo segundo tiene que volver a ingresar.
     */
    public void cambiarClave(String nuevoHash, LocalDateTime cuando) {
        this.passwordHash = nuevoHash;
        this.claveCambiadaEn = cuando.truncatedTo(ChronoUnit.SECONDS).plusSeconds(1);
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    public LocalDateTime getClaveCambiadaEn() {
        return claveCambiadaEn;
    }

    public long getVersion() {
        return version;
    }

    public String getRol() {
        return rol;
    }

    public boolean esAdmin() {
        return "ADMIN".equals(rol);
    }

    public boolean esEmpresa() {
        return "EMPRESA".equals(rol);
    }

    public String getJuegosInteres() {
        return juegosInteres;
    }

    public String getAvatar() {
        return avatar;
    }

    public boolean isNotifEventos() {
        return notifEventos;
    }

    public boolean isNotifComentarios() {
        return notifComentarios;
    }

    /** Datos que la persona puede cambiar en su perfil. Llegan ya validados por el servicio. */
    public void actualizarPerfil(String nombre, String juegosInteres, String avatar, boolean notifEventos,
                                 boolean notifComentarios) {
        this.nombre = nombre;
        this.juegosInteres = juegosInteres;
        this.avatar = avatar;
        this.notifEventos = notifEventos;
        this.notifComentarios = notifComentarios;
    }

    public boolean isActivo() {
        return activo;
    }
}
