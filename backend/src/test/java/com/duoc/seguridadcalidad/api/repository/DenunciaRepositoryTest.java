package com.duoc.seguridadcalidad.api.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.duoc.seguridadcalidad.api.ScriptsBaseDeDatos;
import com.duoc.seguridadcalidad.api.model.Comentario;
import com.duoc.seguridadcalidad.api.model.Denuncia;
import com.duoc.seguridadcalidad.api.model.MotivoDenuncia;
import com.duoc.seguridadcalidad.api.model.Usuario;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/** Denuncias por comentario. Cada prueba se revierte al terminar. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ScriptsBaseDeDatos.class)
@Transactional
class DenunciaRepositoryTest {

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    DenunciaRepository denuncias;

    @Autowired
    ComentarioRepository comentarios;

    @Autowired
    EventoRepository eventos;

    @Autowired
    UsuarioRepository usuarios;

    @Test
    void cuentaBuscaYBorraLasDenunciasDeUnComentario() {
        Usuario ana = usuarios.findByUsername("ana").orElseThrow();
        Usuario diego = usuarios.findByUsername("diego").orElseThrow();
        Usuario admin = usuarios.findByUsername("admin").orElseThrow();
        Comentario uno = comentarios.save(new Comentario(eventos.findById(9L).orElseThrow(), ana, "Uno",
                LocalDateTime.now()));
        Comentario dos = comentarios.save(new Comentario(eventos.findById(9L).orElseThrow(), ana, "Dos",
                LocalDateTime.now()));
        denuncias.save(new Denuncia(uno, diego, MotivoDenuncia.SPAM, LocalDateTime.now()));
        denuncias.save(new Denuncia(uno, admin, MotivoDenuncia.OFENSIVO, LocalDateTime.now()));
        denuncias.save(new Denuncia(dos, diego, MotivoDenuncia.OTRO, LocalDateTime.now()));
        denuncias.flush();

        assertThat(denuncias.existsByComentarioIdAndUsuarioId(uno.getId(), diego.getId())).isTrue();
        assertThat(denuncias.existsByComentarioIdAndUsuarioId(uno.getId(), ana.getId())).isFalse();
        assertThat(denuncias.countByComentarioId(uno.getId())).isEqualTo(2);
        assertThat(denuncias.deComentarios(List.of(uno.getId(), dos.getId()))).hasSize(3);

        assertThat(denuncias.borrarDeComentario(uno.getId())).isEqualTo(2);
        assertThat(denuncias.countByComentarioId(uno.getId())).isZero();
        assertThat(denuncias.countByComentarioId(dos.getId())).isEqualTo(1);
    }

    @Test
    void paraOcultarSoloCuentanCuentasActivasConAntiguedad() {
        Usuario ana = usuarios.findByUsername("ana").orElseThrow();
        Usuario diego = usuarios.findByUsername("diego").orElseThrow();
        Usuario admin = usuarios.findByUsername("admin").orElseThrow();
        Usuario nueva = usuarios.save(new Usuario("recien", "recien@pruebas.cl", "Recien", "hash", "USER"));
        Comentario c = comentarios.save(new Comentario(eventos.findById(9L).orElseThrow(), ana, "Hola",
                LocalDateTime.now()));
        denuncias.save(new Denuncia(c, diego, MotivoDenuncia.SPAM, LocalDateTime.now()));
        denuncias.save(new Denuncia(c, admin, MotivoDenuncia.SPAM, LocalDateTime.now()));
        denuncias.save(new Denuncia(c, nueva, MotivoDenuncia.SPAM, LocalDateTime.now()));
        diego.setActivo(false);
        denuncias.flush();
        // En la base de pruebas las cuentas iniciales se crean al arrancar; se dejan con un mes de antiguedad
        jdbc.update("UPDATE usuarios SET creado_en = ? WHERE username IN ('diego', 'admin')",
                LocalDateTime.now().minusMonths(1));

        LocalDateTime haceUnDia = LocalDateTime.now().minusDays(1);
        // diego esta desactivado y la cuenta nueva no tiene un dia: solo cuenta la denuncia de admin
        assertThat(denuncias.countByComentarioId(c.getId())).isEqualTo(3);
        assertThat(denuncias.contarParaOcultar(c.getId(), haceUnDia)).isEqualTo(1);
        assertThat(denuncias.contarParaOcultar(c.getId(), LocalDateTime.now().plusMinutes(1))).isEqualTo(2);
    }
}
