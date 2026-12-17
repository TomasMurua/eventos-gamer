package com.duoc.seguridadcalidad.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Marca que se publicita en el sitio. La administra una cuenta EMPRESA (o el equipo de LJCS, si no tiene empresa),
 * que elige en que secciones aparece y en que eventos va a estar presente.
 */
@Entity
@Table(name = "banners")
public class Banner {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String marca;

    @Column(nullable = false, length = 160)
    private String mensaje;

    @Column(nullable = false, length = 40)
    private String rubro;

    @Column(nullable = false)
    private boolean activo = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id")
    private Usuario empresa;

    @Column(name = "en_inicio", nullable = false)
    private boolean enInicio;

    @Column(name = "en_busqueda", nullable = false)
    private boolean enBusqueda;

    @Column(name = "en_eventos", nullable = false)
    private boolean enEventos;

    @Column(name = "creado_en")
    private LocalDateTime creadoEn;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "marca_eventos", joinColumns = @JoinColumn(name = "banner_id"),
            inverseJoinColumns = @JoinColumn(name = "evento_id"))
    @OrderBy("fechaHora ASC")
    private Set<Evento> eventos = new LinkedHashSet<>();

    protected Banner() {
    }

    public Banner(Usuario empresa, LocalDateTime creadoEn) {
        this.empresa = empresa;
        this.creadoEn = creadoEn;
    }

    /** Cambia los datos de la marca. Los textos llegan ya validados por el servicio. */
    public void actualizar(String marca, String mensaje, String rubro, boolean activo, boolean enInicio,
                           boolean enBusqueda, boolean enEventos, Set<Evento> eventos) {
        this.marca = marca;
        this.mensaje = mensaje;
        this.rubro = rubro;
        this.activo = activo;
        this.enInicio = enInicio;
        this.enBusqueda = enBusqueda;
        this.enEventos = enEventos;
        this.eventos.clear();
        this.eventos.addAll(eventos);
    }

    public Long getId() {
        return id;
    }

    public String getMarca() {
        return marca;
    }

    public String getMensaje() {
        return mensaje;
    }

    public String getRubro() {
        return rubro;
    }

    public boolean isActivo() {
        return activo;
    }

    public Usuario getEmpresa() {
        return empresa;
    }

    public boolean isEnInicio() {
        return enInicio;
    }

    public boolean isEnBusqueda() {
        return enBusqueda;
    }

    public boolean isEnEventos() {
        return enEventos;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    public Set<Evento> getEventos() {
        return eventos;
    }

    /** true si la marca pertenece a la cuenta de empresa indicada. */
    public boolean esDe(Usuario usuario) {
        return empresa != null && usuario != null && empresa.getId().equals(usuario.getId());
    }
}
