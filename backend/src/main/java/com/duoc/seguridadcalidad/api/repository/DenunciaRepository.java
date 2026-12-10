package com.duoc.seguridadcalidad.api.repository;

import com.duoc.seguridadcalidad.api.model.Denuncia;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DenunciaRepository extends JpaRepository<Denuncia, Long> {

    boolean existsByComentarioIdAndUsuarioId(Long comentarioId, Long usuarioId);

    long countByComentarioId(Long comentarioId);

    /**
     * Denuncias que cuentan para ocultar un comentario: las de cuentas activas creadas antes de la fecha dada.
     * Las de cuentas nuevas o desactivadas igual llegan a la cola, pero no ocultan nada por si solas.
     */
    @Query("select count(d) from Denuncia d where d.comentario.id = :comentarioId and d.usuario.activo = true "
            + "and d.usuario.creadoEn <= :creadaAntesDe")
    long contarParaOcultar(@Param("comentarioId") Long comentarioId,
                           @Param("creadaAntesDe") LocalDateTime creadaAntesDe);

    /** Denuncias de varios comentarios a la vez, para armar la cola de moderacion sin una consulta por fila. */
    @Query("select d from Denuncia d where d.comentario.id in :ids")
    List<Denuncia> deComentarios(@Param("ids") Collection<Long> ids);

    /** Al aprobar un comentario se descartan sus denuncias: ya se revisaron. */
    @Modifying
    @Query("delete from Denuncia d where d.comentario.id = :comentarioId")
    int borrarDeComentario(@Param("comentarioId") Long comentarioId);
}
