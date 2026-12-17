package com.duoc.seguridadcalidad.api.dto;

import com.duoc.seguridadcalidad.api.model.Banner;
import java.time.LocalDateTime;
import java.util.List;

/** Marca vista por la empresa duena, con sus secciones y los eventos en los que estara. */
public record MarcaDto(Long id, String marca, String mensaje, String rubro, boolean activo, boolean enInicio,
                       boolean enBusqueda, boolean enEventos, List<EventoRef> eventos) {

    /** Evento elegido por la marca. */
    public record EventoRef(Long id, String nombre, LocalDateTime fechaHora) {
    }

    public static MarcaDto de(Banner b) {
        List<EventoRef> eventos = b.getEventos().stream()
                .map(e -> new EventoRef(e.getId(), e.getNombre(), e.getFechaHora()))
                .toList();
        return new MarcaDto(b.getId(), b.getMarca(), b.getMensaje(), b.getRubro(), b.isActivo(), b.isEnInicio(),
                b.isEnBusqueda(), b.isEnEventos(), eventos);
    }
}
