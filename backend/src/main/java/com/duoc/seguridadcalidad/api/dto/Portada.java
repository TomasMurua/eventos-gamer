package com.duoc.seguridadcalidad.api.dto;

import java.util.List;

/**
 * Contenido de la pagina de inicio: eventos recientes, populares (solo los que todavia no ocurren), destacados, avisos
 * de las marcas que eligieron el inicio, muro de la comunidad y proximos eventos.
 */
public record Portada(
        List<EventoResumen> recientes,
        List<EventoResumen> populares,
        List<EventoResumen> destacados,
        List<BannerDto> banners,
        List<CompartidoDto> compartidos,
        List<EventoResumen> proximos) {
}
