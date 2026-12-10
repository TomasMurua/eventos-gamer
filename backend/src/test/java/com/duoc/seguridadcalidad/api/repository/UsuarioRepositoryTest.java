package com.duoc.seguridadcalidad.api.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.duoc.seguridadcalidad.api.ScriptsBaseDeDatos;
import com.duoc.seguridadcalidad.api.model.Usuario;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

/** Consultas propias de UsuarioRepository. Cada prueba se revierte al terminar. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ScriptsBaseDeDatos.class)
@Transactional
class UsuarioRepositoryTest {

    @Autowired
    UsuarioRepository usuarios;

    @Autowired
    EntityManager em;

    Usuario guardar(String username, String email, String nombre, String rol) {
        return usuarios.saveAndFlush(new Usuario(username, email, nombre, "hash", rol));
    }

    @Test
    void loginBuscaPorUsuarioOCorreoSinDistinguirMayusculas() {
        assertThat(usuarios.findFirstByUsernameIgnoreCaseOrEmailIgnoreCase("ANA", "ANA")).get()
                .extracting(Usuario::getUsername).isEqualTo("ana");
        assertThat(usuarios.findFirstByUsernameIgnoreCaseOrEmailIgnoreCase("Diego@EventosGamer.cl",
                "Diego@EventosGamer.cl")).get().extracting(Usuario::getUsername).isEqualTo("diego");
        assertThat(usuarios.findFirstByUsernameIgnoreCaseOrEmailIgnoreCase("nadie", "nadie")).isEmpty();
        assertThat(usuarios.existsByUsernameIgnoreCaseOrEmailIgnoreCase("x", "ADMIN@eventosgamer.cl")).isTrue();
        assertThat(usuarios.existsByUsernameIgnoreCaseOrEmailIgnoreCase("x", "y@z.cl")).isFalse();
    }

    @Test
    void buscarUsaElEscapeParaComodines() {
        Usuario conPorcentaje = guardar("repo_100", "cien@pruebas.cl", "Cien por ciento", "USER");
        guardar("repoX100", "otro@pruebas.cl", "Otro", "USER");

        // "_" escapado con "!" solo encuentra el guion bajo literal
        assertThat(usuarios.buscar("%repo!_100%")).extracting(Usuario::getId).containsExactly(conPorcentaje.getId());
        // Sin escapar, "_" es comodin y encuentra los dos
        assertThat(usuarios.buscar("%repo_100%")).hasSize(2);
        // Busca tambien en correo y nombre
        assertThat(usuarios.buscar("%cien@%")).hasSize(1);
        assertThat(usuarios.buscar("%por ciento%")).hasSize(1);
        assertThat(usuarios.findAllByOrderByIdAsc()).first().extracting(Usuario::getUsername).isEqualTo("ana");
    }

    @Test
    void correoRepetidoEnOtraCuentaYAdministradoresActivos() {
        Usuario ana = usuarios.findByUsername("ana").orElseThrow();
        assertThat(usuarios.existsByEmailIgnoreCaseAndIdNot("ANA@eventosgamer.cl", ana.getId())).isFalse();
        assertThat(usuarios.existsByEmailIgnoreCaseAndIdNot("diego@eventosgamer.cl", ana.getId())).isTrue();

        int antes = usuarios.bloquearAdministradoresActivos().size();
        Usuario inactivo = guardar("admin-inactivo", "inactivo@pruebas.cl", "Inactivo", "ADMIN");
        inactivo.setActivo(false);
        usuarios.saveAndFlush(inactivo);
        guardar("admin-activo", "activo@pruebas.cl", "Activo", "ADMIN");
        assertThat(usuarios.bloquearAdministradoresActivos()).hasSize(antes + 1)
                .allMatch(u -> u.esAdmin() && u.isActivo());
        assertThat(usuarios.bloquear(ana.getId())).get().extracting(Usuario::getUsername).isEqualTo("ana");
        assertThat(usuarios.bloquear(987654L)).isEmpty();
    }

    @Test
    void horaDelCambioDeClaveSeGuardaEnSegundosEnteros() {
        Usuario cuenta = guardar("cambio-clave", "cambio@pruebas.cl", "Cambio", "USER");
        LocalDateTime cuando = LocalDateTime.of(2026, 12, 7, 10, 0, 0, 700_000_000);
        cuenta.cambiarClave("otro-hash", cuando);
        usuarios.saveAndFlush(cuenta);
        em.clear();

        LocalDateTime guardada = usuarios.findById(cuenta.getId()).orElseThrow().getClaveCambiadaEn();
        // La columna DATETIME no recibe fracciones que pueda redondear: queda exactamente el segundo siguiente
        assertThat(guardada).isEqualTo(LocalDateTime.of(2026, 12, 7, 10, 0, 1));
    }
}
