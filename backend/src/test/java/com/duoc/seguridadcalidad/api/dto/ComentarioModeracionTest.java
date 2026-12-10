package com.duoc.seguridadcalidad.api.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.api.model.Comentario;
import com.duoc.seguridadcalidad.api.model.Denuncia;
import com.duoc.seguridadcalidad.api.model.Evento;
import com.duoc.seguridadcalidad.api.model.MotivoDenuncia;
import com.duoc.seguridadcalidad.api.model.Usuario;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class ComentarioModeracionTest {

    final Usuario autor = new Usuario("ana", "ana@correo.cl", "Ana", "hash", "USER");
    final Usuario otro = new Usuario("diego", "diego@correo.cl", "Diego", "hash", "USER");

    Comentario comentario() {
        Evento evento = mock(Evento.class);
        when(evento.getId()).thenReturn(4L);
        when(evento.getNombre()).thenReturn("Lanzamiento");
        return new Comentario(evento, autor, "Texto", LocalDateTime.of(2026, 12, 1, 10, 0));
    }

    @Test
    void agrupaLasDenunciasPorMotivo() {
        Comentario c = comentario();
        List<Denuncia> denuncias = List.of(new Denuncia(c, otro, MotivoDenuncia.SPAM, LocalDateTime.now()),
                new Denuncia(c, otro, MotivoDenuncia.SPAM, LocalDateTime.now()),
                new Denuncia(c, otro, MotivoDenuncia.ILEGAL, LocalDateTime.now()));

        ComentarioModeracion m = ComentarioModeracion.de(c, denuncias);

        assertThat(m.eventoId()).isEqualTo(4L);
        assertThat(m.evento()).isEqualTo("Lanzamiento");
        assertThat(m.autor()).isEqualTo("ana");
        assertThat(m.estado()).isEqualTo("PUBLICADO");
        assertThat(m.denuncias()).containsEntry(MotivoDenuncia.SPAM, 2L).containsEntry(MotivoDenuncia.ILEGAL, 1L);
        assertThat(m.totalDenuncias()).isEqualTo(3);
        assertThat(m.moderadoPor()).isNull();
    }

    @Test
    void muestraQuienLoModero() {
        Comentario c = comentario();
        Usuario admin = new Usuario("admin", "admin@correo.cl", "Admin", "hash", "ADMIN");
        LocalDateTime cuando = LocalDateTime.of(2026, 12, 2, 9, 0);
        c.rechazar(admin, cuando);

        ComentarioModeracion m = ComentarioModeracion.de(c, List.of());

        assertThat(m.moderadoPor()).isEqualTo("admin");
        assertThat(m.moderadoEn()).isEqualTo(cuando);
        assertThat(m.estado()).isEqualTo("RECHAZADO");
        assertThat(m.denuncias()).isEmpty();
    }
}
