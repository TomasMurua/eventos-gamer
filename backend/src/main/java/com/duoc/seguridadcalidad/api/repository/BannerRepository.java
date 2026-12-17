package com.duoc.seguridadcalidad.api.repository;

import com.duoc.seguridadcalidad.api.model.Banner;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BannerRepository extends JpaRepository<Banner, Long> {

    List<Banner> findByActivoTrue();

    /**
     * Condicion para mostrar una marca en el sitio: activa, y si es de una empresa, que la cuenta siga activa y con rol
     * EMPRESA (si un administrador la desactiva o le cambia el rol, sus avisos dejan de salir).
     */
    String PUBLICABLE = "b.activo = true and (b.empresa is null or (b.empresa.activo = true and b.empresa.rol = 'EMPRESA'))";

    /** Marcas publicables que eligieron la pagina de inicio. */
    @Query("select b from Banner b left join b.empresa where " + PUBLICABLE + " and b.enInicio = true order by b.id")
    List<Banner> publicablesEnInicio();

    /** Marcas publicables que eligieron la busqueda de eventos. */
    @Query("select b from Banner b left join b.empresa where " + PUBLICABLE + " and b.enBusqueda = true order by b.id")
    List<Banner> publicablesEnBusqueda();

    /** Marcas publicables que eligieron las paginas de detalle de los eventos. */
    @Query("select b from Banner b left join b.empresa where " + PUBLICABLE + " and b.enEventos = true order by b.id")
    List<Banner> publicablesEnEventos();

    /** Marcas publicables que estaran presentes en un evento. */
    @Query("select b from Banner b join b.eventos e left join b.empresa where e.id = :eventoId and " + PUBLICABLE
            + " order by b.marca")
    List<Banner> presentesEn(@Param("eventoId") Long eventoId);

    /** Marcas de una empresa, con sus eventos en la misma consulta. */
    @EntityGraph(attributePaths = "eventos")
    List<Banner> findByEmpresaIdOrderByIdAsc(Long empresaId);

    /** Busca una marca solo dentro de las de la empresa: la de otra empresa se ve igual que una inexistente. */
    @EntityGraph(attributePaths = "eventos")
    Optional<Banner> findByIdAndEmpresaId(Long id, Long empresaId);

    long countByEmpresaId(Long empresaId);
}
