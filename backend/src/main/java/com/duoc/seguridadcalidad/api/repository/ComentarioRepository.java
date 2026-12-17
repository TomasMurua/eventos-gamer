package com.duoc.seguridadcalidad.api.repository;

import com.duoc.seguridadcalidad.api.model.Comentario;
import com.duoc.seguridadcalidad.api.model.EstadoComentario;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ComentarioRepository extends JpaRepository<Comentario, Long> {

    /**
     * Comentarios mas recientes que puede ver un usuario: los publicados y los suyos que esperan revision.
     * Trae el autor en la misma consulta (sin una consulta extra por comentario).
     */
    @Query("select c from Comentario c join fetch c.usuario where c.evento.id = :eventoId and "
            + "(c.estado = com.duoc.seguridadcalidad.api.model.EstadoComentario.PUBLICADO or "
            + "(c.estado = com.duoc.seguridadcalidad.api.model.EstadoComentario.PENDIENTE and c.usuario.id = :usuarioId)) "
            + "order by c.creadoEn desc")
    List<Comentario> visibles(@Param("eventoId") Long eventoId, @Param("usuarioId") Long usuarioId, Pageable pagina);

    /** Cola de moderacion: comentarios en un estado, con su autor y su evento. */
    @Query("select c from Comentario c join fetch c.usuario join fetch c.evento where c.estado = :estado "
            + "order by c.creadoEn desc")
    List<Comentario> porEstado(@Param("estado") EstadoComentario estado, Pageable pagina);

    /** Comentarios publicados que tienen al menos una denuncia. */
    @Query("select c from Comentario c join fetch c.usuario join fetch c.evento where "
            + "c.estado = com.duoc.seguridadcalidad.api.model.EstadoComentario.PUBLICADO and "
            + "exists (select 1 from Denuncia d where d.comentario = c) order by c.creadoEn desc")
    List<Comentario> publicadosConDenuncias(Pageable pagina);

    long countByEstado(EstadoComentario estado);

    /** Comentarios publicados por otras personas en los eventos de un autor, desde una fecha (para sus avisos). */
    @Query("select c from Comentario c join fetch c.usuario join fetch c.evento where c.evento.autor.id = :autorId "
            + "and c.usuario.id <> :autorId and c.creadoEn >= :desde and "
            + "c.estado = com.duoc.seguridadcalidad.api.model.EstadoComentario.PUBLICADO order by c.creadoEn desc")
    List<Comentario> recientesEnEventosDe(@Param("autorId") Long autorId, @Param("desde") LocalDateTime desde,
                                         Pageable pagina);

    @Query("select count(c) from Comentario c where "
            + "c.estado = com.duoc.seguridadcalidad.api.model.EstadoComentario.PUBLICADO and "
            + "exists (select 1 from Denuncia d where d.comentario = c)")
    long contarPublicadosConDenuncias();

    Optional<Comentario> findByIdAndEventoId(Long id, Long eventoId);

    /** SELECT ... FOR UPDATE: dos denuncias o dos moderaciones del mismo comentario se procesan de a una. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Comentario c where c.id = :id")
    Optional<Comentario> bloquear(@Param("id") Long id);

    /**
     * Busca y bloquea en una sola lectura. Tiene que ser la primera consulta de la transaccion: asi las lecturas
     * que vienen despues ven las denuncias que otra transaccion confirmo mientras se esperaba el bloqueo.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Comentario c where c.id = :id and c.evento.id = :eventoId")
    Optional<Comentario> bloquearEnEvento(@Param("id") Long id, @Param("eventoId") Long eventoId);
}
