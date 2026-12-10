package com.duoc.seguridadcalidad.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "evento_comentarios")
public class Comentario {

    /** Largo maximo del motivo de revision en la base de datos. */
    static final int LARGO_MOTIVO = 160;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "evento_id", nullable = false)
    private Evento evento;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false, length = 1000)
    private String texto;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private EstadoComentario estado = EstadoComentario.PUBLICADO;

    /** Por que quedo en revision (filtro automatico o denuncias). */
    @Column(name = "motivo_revision", length = LARGO_MOTIVO)
    private String motivoRevision;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "moderado_por")
    private Usuario moderadoPor;

    @Column(name = "moderado_en")
    private LocalDateTime moderadoEn;

    protected Comentario() {
    }

    public Comentario(Evento evento, Usuario usuario, String texto, LocalDateTime creadoEn) {
        this.evento = evento;
        this.usuario = usuario;
        this.texto = texto;
        this.creadoEn = creadoEn;
    }

    /** Lo saca de la vista publica hasta que un administrador lo revise. */
    public void retener(String motivo) {
        this.estado = EstadoComentario.PENDIENTE;
        this.motivoRevision = motivo.length() > LARGO_MOTIVO ? motivo.substring(0, LARGO_MOTIVO) : motivo;
    }

    /** Un administrador lo publica (o lo vuelve a publicar tras revisar las denuncias). */
    public void aprobar(Usuario admin, LocalDateTime cuando) {
        this.estado = EstadoComentario.PUBLICADO;
        this.moderadoPor = admin;
        this.moderadoEn = cuando;
    }

    /** Un administrador lo rechaza: deja de mostrarse, pero queda guardado. */
    public void rechazar(Usuario admin, LocalDateTime cuando) {
        this.estado = EstadoComentario.RECHAZADO;
        this.moderadoPor = admin;
        this.moderadoEn = cuando;
    }

    public boolean esDe(Usuario otro) {
        return otro != null && usuario.getId().equals(otro.getId());
    }

    public Long getId() {
        return id;
    }

    public Evento getEvento() {
        return evento;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public String getTexto() {
        return texto;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    public EstadoComentario getEstado() {
        return estado;
    }

    public String getMotivoRevision() {
        return motivoRevision;
    }

    public Usuario getModeradoPor() {
        return moderadoPor;
    }

    public LocalDateTime getModeradoEn() {
        return moderadoEn;
    }
}
