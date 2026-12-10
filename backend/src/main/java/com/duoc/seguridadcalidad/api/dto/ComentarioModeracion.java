package com.duoc.seguridadcalidad.api.dto;

import com.duoc.seguridadcalidad.api.model.Comentario;
import com.duoc.seguridadcalidad.api.model.Denuncia;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.duoc.seguridadcalidad.api.model.MotivoDenuncia;

/** Comentario en la cola de moderacion, con sus denuncias agrupadas por motivo. */
public record ComentarioModeracion(Long id, Long eventoId, String evento, String autor, String texto,
                                   LocalDateTime fecha, String estado, String motivoRevision,
                                   Map<MotivoDenuncia, Long> denuncias, long totalDenuncias, String moderadoPor,
                                   LocalDateTime moderadoEn) {

    public static ComentarioModeracion de(Comentario c, List<Denuncia> denunciasDelComentario) {
        Map<MotivoDenuncia, Long> porMotivo = denunciasDelComentario.stream()
                .collect(Collectors.groupingBy(Denuncia::getMotivo, () -> new EnumMap<>(MotivoDenuncia.class),
                        Collectors.counting()));
        String moderador = c.getModeradoPor() == null ? null : c.getModeradoPor().getUsername();
        return new ComentarioModeracion(c.getId(), c.getEvento().getId(), c.getEvento().getNombre(),
                c.getUsuario().getUsername(), c.getTexto(), c.getCreadoEn(), c.getEstado().name(),
                c.getMotivoRevision(), porMotivo, denunciasDelComentario.size(), moderador, c.getModeradoEn());
    }
}
