package com.duoc.seguridadcalidad.api.model;

/** Estado de un comentario segun la moderacion. Solo los PUBLICADOS se muestran a todos. */
public enum EstadoComentario {
    /** Visible en el detalle del evento. */
    PUBLICADO,
    /** Retenido por el filtro automatico o por denuncias; solo lo ven su autor y los administradores. */
    PENDIENTE,
    /** Un administrador lo rechazo: no se muestra, pero queda guardado como registro. */
    RECHAZADO
}
