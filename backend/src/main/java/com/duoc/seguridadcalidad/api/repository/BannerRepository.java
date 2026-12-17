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

    /** Marcas activas que eligieron la pagina de inicio. */
    List<Banner> findByActivoTrueAndEnInicioTrueOrderByIdAsc();

    /** Marcas activas que eligieron la busqueda de eventos. */
    List<Banner> findByActivoTrueAndEnBusquedaTrueOrderByIdAsc();

    /** Marcas activas que eligieron las paginas de detalle de los eventos. */
    List<Banner> findByActivoTrueAndEnEventosTrueOrderByIdAsc();

    /** Marcas activas que estaran presentes en un evento. */
    @Query("select b from Banner b join b.eventos e where e.id = :eventoId and b.activo = true order by b.marca")
    List<Banner> presentesEn(@Param("eventoId") Long eventoId);

    /** Marcas de una empresa, con sus eventos en la misma consulta. */
    @EntityGraph(attributePaths = "eventos")
    List<Banner> findByEmpresaIdOrderByIdAsc(Long empresaId);

    /** Busca una marca solo dentro de las de la empresa: la de otra empresa se ve igual que una inexistente. */
    @EntityGraph(attributePaths = "eventos")
    Optional<Banner> findByIdAndEmpresaId(Long id, Long empresaId);

    long countByEmpresaId(Long empresaId);
}
