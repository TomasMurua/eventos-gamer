package com.duoc.seguridadcalidad.api.dto;

import java.util.List;

/** Una vista de la moderacion (pendientes, denunciados o rechazados) y el total de cada una. */
public record ColaModeracion(String vista, long pendientes, long denunciados, long rechazados,
                             List<ComentarioModeracion> comentarios) {
}
