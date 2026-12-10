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

/** Denuncia de un usuario contra un comentario. Hay una sola por usuario y comentario. */
@Entity
@Table(name = "comentario_denuncias")
public class Denuncia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "comentario_id", nullable = false)
    private Comentario comentario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private MotivoDenuncia motivo;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    protected Denuncia() {
    }

    public Denuncia(Comentario comentario, Usuario usuario, MotivoDenuncia motivo, LocalDateTime creadoEn) {
        this.comentario = comentario;
        this.usuario = usuario;
        this.motivo = motivo;
        this.creadoEn = creadoEn;
    }

    public Long getId() {
        return id;
    }

    public Comentario getComentario() {
        return comentario;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public MotivoDenuncia getMotivo() {
        return motivo;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }
}
