package com.duoc.seguridadcalidad.api.service;

import com.duoc.seguridadcalidad.api.dto.ColaModeracion;
import com.duoc.seguridadcalidad.api.dto.ComentarioModeracion;
import com.duoc.seguridadcalidad.api.dto.DenunciaRespuesta;
import com.duoc.seguridadcalidad.api.error.ConflictoException;
import com.duoc.seguridadcalidad.api.error.DemasiadasSolicitudesException;
import com.duoc.seguridadcalidad.api.error.SolicitudInvalidaException;
import com.duoc.seguridadcalidad.api.model.Comentario;
import com.duoc.seguridadcalidad.api.model.Denuncia;
import com.duoc.seguridadcalidad.api.model.EstadoComentario;
import com.duoc.seguridadcalidad.api.model.MotivoDenuncia;
import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.repository.ComentarioRepository;
import com.duoc.seguridadcalidad.api.repository.DenunciaRepository;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;
import com.duoc.seguridadcalidad.api.security.LimiteFrecuencia;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Moderacion de comentarios: los usuarios denuncian comentarios ofensivos o ilegales y los administradores
 * revisan la cola (lo que retuvo el filtro automatico y lo denunciado) para aprobar, rechazar o eliminar.
 */
@Service
public class ModeracionService {

    private static final Logger log = LoggerFactory.getLogger("seguridad");

    /** Con esta cantidad de denuncias de usuarios distintos el comentario se oculta hasta que lo revisen. */
    static final int DENUNCIAS_PARA_OCULTAR = 3;
    /** Maximo de denuncias por usuario por hora, para que nadie use las denuncias para ocultar todo. */
    static final int DENUNCIAS_POR_HORA = 20;
    /**
     * Antiguedad minima de una cuenta para que su denuncia cuente al ocultar un comentario: si no, bastaria con
     * registrar tres cuentas nuevas para esconder cualquier comentario.
     */
    static final Duration ANTIGUEDAD_PARA_OCULTAR = Duration.ofDays(1);
    /** La cola muestra hasta esta cantidad de comentarios por vista. */
    static final int TAMANO_COLA = 100;

    /** Vistas de la cola de moderacion. */
    public enum Vista { PENDIENTES, DENUNCIADOS, RECHAZADOS }

    private final ComentarioRepository comentarios;
    private final DenunciaRepository denuncias;
    private final UsuarioRepository usuarios;
    private final LimiteFrecuencia limites;

    public ModeracionService(ComentarioRepository comentarios, DenunciaRepository denuncias,
                             UsuarioRepository usuarios, LimiteFrecuencia limites) {
        this.comentarios = comentarios;
        this.denuncias = denuncias;
        this.usuarios = usuarios;
        this.limites = limites;
    }

    /**
     * Registra la denuncia de un usuario. No se puede denunciar un comentario propio ni dos veces el mismo.
     * Al llegar a DENUNCIAS_PARA_OCULTAR denuncias de cuentas activas con un dia de antiguedad, el comentario
     * pasa a revision y deja de mostrarse. Si un administrador ya lo aprobo, las denuncias nuevas solo lo
     * devuelven a la cola de denunciados: no lo ocultan otra vez.
     */
    @Transactional
    public DenunciaRespuesta denunciar(Long eventoId, Long comentarioId, String username, MotivoDenuncia motivo) {
        // Primera lectura con bloqueo de la fila: dos denuncias simultaneas del mismo comentario se cuentan de a una
        Comentario c = comentarios.bloquearEnEvento(comentarioId, eventoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (c.getEstado() != EstadoComentario.PUBLICADO) {
            // Los comentarios en revision o rechazados no se muestran a otros usuarios
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        Usuario usuario = usuario(username);
        if (c.esDe(usuario)) {
            throw new SolicitudInvalidaException("No puedes denunciar tu propio comentario");
        }
        if (denuncias.existsByComentarioIdAndUsuarioId(comentarioId, usuario.getId())) {
            throw new ConflictoException("Ya denunciaste este comentario");
        }
        if (!limites.intentar("denuncia:" + username, DENUNCIAS_POR_HORA, Duration.ofHours(1))) {
            log.warn("Limite de denuncias alcanzado: usuario={}", username);
            throw new DemasiadasSolicitudesException("Hiciste muchas denuncias en poco tiempo. Intenta más tarde.");
        }
        LocalDateTime ahora = LocalDateTime.now();
        denuncias.save(new Denuncia(c, usuario, motivo, ahora));
        long total = denuncias.countByComentarioId(comentarioId);
        long validas = denuncias.contarParaOcultar(comentarioId, ahora.minus(ANTIGUEDAD_PARA_OCULTAR));
        log.info("Comentario denunciado: comentario={} usuario={} motivo={} total={} validas={}", comentarioId,
                username, motivo, total, validas);
        if (c.getModeradoEn() == null && validas >= DENUNCIAS_PARA_OCULTAR) {
            c.retener("Ocultado por " + validas + " denuncias de usuarios");
            log.warn("Comentario ocultado por denuncias: comentario={} validas={}", comentarioId, validas);
            return new DenunciaRespuesta(true);
        }
        return new DenunciaRespuesta(false);
    }

    /** Cola de moderacion para la vista pedida, con el total de cada vista. */
    @Transactional(readOnly = true)
    public ColaModeracion cola(Vista vista) {
        PageRequest pagina = PageRequest.of(0, TAMANO_COLA);
        List<Comentario> lista = switch (vista) {
            case PENDIENTES -> comentarios.porEstado(EstadoComentario.PENDIENTE, pagina);
            case DENUNCIADOS -> comentarios.publicadosConDenuncias(pagina);
            case RECHAZADOS -> comentarios.porEstado(EstadoComentario.RECHAZADO, pagina);
        };
        Map<Long, List<Denuncia>> porComentario = lista.isEmpty() ? Map.of()
                : denuncias.deComentarios(lista.stream().map(Comentario::getId).toList()).stream()
                        .collect(Collectors.groupingBy(d -> d.getComentario().getId()));
        List<ComentarioModeracion> filas = lista.stream()
                .map(c -> ComentarioModeracion.de(c, porComentario.getOrDefault(c.getId(), List.of())))
                .toList();
        return new ColaModeracion(vista.name(), comentarios.countByEstado(EstadoComentario.PENDIENTE),
                comentarios.contarPublicadosConDenuncias(), comentarios.countByEstado(EstadoComentario.RECHAZADO),
                filas);
    }

    /** Publica el comentario (o lo mantiene publicado) y descarta sus denuncias, que ya se revisaron. */
    @Transactional
    public void aprobar(Long comentarioId, String adminUsername) {
        Comentario c = bloquear(comentarioId);
        c.aprobar(usuario(adminUsername), LocalDateTime.now());
        int descartadas = denuncias.borrarDeComentario(comentarioId);
        log.info("Comentario aprobado: comentario={} admin={} denunciasDescartadas={}", comentarioId, adminUsername,
                descartadas);
    }

    /** Deja de mostrar el comentario, pero lo guarda como registro de la moderacion. */
    @Transactional
    public void rechazar(Long comentarioId, String adminUsername) {
        Comentario c = bloquear(comentarioId);
        c.rechazar(usuario(adminUsername), LocalDateTime.now());
        log.info("Comentario rechazado: comentario={} admin={} autor={}", comentarioId, adminUsername,
                c.getUsuario().getUsername());
    }

    /** Borra el comentario y sus denuncias. */
    @Transactional
    public void eliminar(Long comentarioId, String adminUsername) {
        Comentario c = bloquear(comentarioId);
        comentarios.delete(c);
        log.info("Comentario eliminado en moderacion: comentario={} admin={}", comentarioId, adminUsername);
    }

    private Comentario bloquear(Long comentarioId) {
        return comentarios.bloquear(comentarioId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private Usuario usuario(String username) {
        return usuarios.findByUsername(username).orElseThrow(() -> new AccessDeniedException("sin usuario"));
    }
}
