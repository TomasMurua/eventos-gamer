package com.duoc.seguridadcalidad.api.model;

/** Motivos por los que un usuario puede denunciar un comentario. */
public enum MotivoDenuncia {
    OFENSIVO("Lenguaje ofensivo, insultos o acoso"),
    ILEGAL("Contenido ilegal"),
    SPAM("Spam o publicidad"),
    OTRO("Otro motivo");

    private final String descripcion;

    MotivoDenuncia(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }
}
