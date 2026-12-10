package com.duoc.seguridadcalidad.api.dto;

import com.duoc.seguridadcalidad.api.model.MotivoDenuncia;
import jakarta.validation.constraints.NotNull;

/** Denuncia de un comentario: solo se elige el motivo de una lista cerrada. */
public record DenunciaRequest(@NotNull MotivoDenuncia motivo) {
}
