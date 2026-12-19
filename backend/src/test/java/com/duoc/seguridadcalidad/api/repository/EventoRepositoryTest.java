package com.duoc.seguridadcalidad.api.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.duoc.seguridadcalidad.api.ScriptsBaseDeDatos;
import com.duoc.seguridadcalidad.api.dto.EventoResumen;
import com.duoc.seguridadcalidad.api.model.Evento;
import com.duoc.seguridadcalidad.api.model.Modalidad;
import com.duoc.seguridadcalidad.api.service.EventoService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;

/** Consultas de la portada, los filtros y la busqueda. Cada prueba se revierte al terminar. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ScriptsBaseDeDatos.class)
@Transactional
class EventoRepositoryTest {

    @Autowired
    EventoRepository eventos;

    @Autowired
    UsuarioRepository usuarios;

    @Autowired
    EventoService service;

    @Test
    void listadosDeLaPortada() {
        List<Evento> recientes = eventos.findAllByOrderByPublicadoEnDesc(PageRequest.of(0, 4));
        assertThat(recientes).hasSize(4).isSortedAccordingTo(Comparator.comparing(Evento::getPublicadoEn).reversed());
        // Fecha fija para que la prueba no dependa del dia: los datos de ejemplo tienen eventos antes y despues de ella
        LocalDateTime corte = LocalDateTime.of(2026, 12, 1, 0, 0);
        assertThat(eventos.findByFechaHoraAfterOrderByPopularidadDesc(corte, PageRequest.of(0, 4)))
                .isNotEmpty().allMatch(e -> e.getFechaHora().isAfter(corte))
                .isSortedAccordingTo(Comparator.comparing(Evento::getPopularidad).reversed());
        assertThat(eventos.findByDestacadoTrueOrderByFechaHoraAsc()).isNotEmpty().allMatch(Evento::isDestacado)
                .isSortedAccordingTo(Comparator.comparing(Evento::getFechaHora));
    }

    @Test
    void eventosDeUnAutor() {
        Long ana = usuarios.findByUsername("ana").orElseThrow().getId();
        assertThat(eventos.findByAutorIdOrderByFechaHoraAsc(ana)).extracting(Evento::getId).contains(2L);
        assertThat(eventos.findByAutorIdOrderByFechaHoraAsc(987654L)).isEmpty();
    }

    @Test
    void valoresDistintosYOrdenadosParaLosFiltros() {
        assertThat(eventos.videojuegos()).contains("Valorant", "Celeste")
                .doesNotHaveDuplicates();
        assertThat(eventos.categorias()).contains("Torneo", "Retro").doesNotHaveDuplicates();
        assertThat(eventos.paises()).contains("Chile", "Perú").doesNotHaveDuplicates();
        // Los eventos online no tienen ciudad y no aparecen como null
        assertThat(eventos.ciudades()).contains("Santiago", "Temuco").doesNotContainNull().doesNotHaveDuplicates();
    }

    @Test
    void busquedaConTodosLosFiltros() {
        List<EventoResumen> r = service.buscar(" copa ", "VALORANT", "torneo", "perú", LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 29), Modalidad.ONLINE);
        assertThat(r).extracting(EventoResumen::id).containsExactly(8L);
        // "hasta" incluye todo el dia indicado
        assertThat(service.buscar(null, "Valorant", null, null, null, LocalDate.of(2026, 11, 28), null)).isEmpty();
        assertThat(service.buscar("  ", " ", null, "", null, null, null)).hasSizeGreaterThanOrEqualTo(10);
    }
}
