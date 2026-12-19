package com.duoc.seguridadcalidad.api.repository;

import com.duoc.seguridadcalidad.api.model.Evento;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventoRepository extends JpaRepository<Evento, Long>, JpaSpecificationExecutor<Evento> {

    List<Evento> findAllByOrderByPublicadoEnDesc(Pageable pageable);

    /** Eventos que todavia no ocurren, del mas popular al menos popular. */
    List<Evento> findByFechaHoraAfterOrderByPopularidadDesc(LocalDateTime desde, Pageable pageable);

    List<Evento> findByDestacadoTrueOrderByFechaHoraAsc();

    List<Evento> findByAutorIdOrderByFechaHoraAsc(Long autorId);

    /** Proximos eventos: los que todavia no ocurren, del mas cercano al mas lejano. */
    List<Evento> findByFechaHoraAfterOrderByFechaHoraAsc(LocalDateTime desde, Pageable pageable);

    /** Proximos eventos de los videojuegos indicados (en minusculas). */
    @Query("select e from Evento e where e.fechaHora > :desde and lower(e.videojuego) in :juegos order by e.fechaHora")
    List<Evento> proximosDeJuegos(@Param("desde") LocalDateTime desde, @Param("juegos") List<String> juegos,
                                  Pageable pageable);

    @Query("select distinct e.videojuego from Evento e order by e.videojuego")
    List<String> videojuegos();

    @Query("select distinct e.categoria from Evento e order by e.categoria")
    List<String> categorias();

    @Query("select distinct e.pais from Evento e order by e.pais")
    List<String> paises();

    @Query("select distinct e.ciudad from Evento e where e.ciudad is not null order by e.ciudad")
    List<String> ciudades();
}
