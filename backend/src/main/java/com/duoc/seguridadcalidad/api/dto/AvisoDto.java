package com.duoc.seguridadcalidad.api.dto;

import java.time.LocalDateTime;

/**
 * Aviso que se muestra en el perfil. tipo es EVENTO (un evento proximo de un juego de interes) o COMENTARIO
 * (alguien comento un evento que publico la persona).
 */
public record AvisoDto(String tipo, String texto, Long eventoId, String evento, LocalDateTime fecha) {
}
