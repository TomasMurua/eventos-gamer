package com.duoc.seguridadcalidad.api.security;

import static com.duoc.seguridadcalidad.api.ApoyoPruebas.token;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.duoc.seguridadcalidad.api.ScriptsBaseDeDatos;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

/** Reglas de acceso de la cadena de filtros y codificador de contrasenas. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ScriptsBaseDeDatos.class)
class SecurityConfigTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper mapper;

    @Autowired
    PasswordEncoder encoder;

    @Test
    void rutasPublicasYPrivadas() throws Exception {
        mvc.perform(get("/api/portada")).andExpect(status().isOk());
        mvc.perform(get("/api/eventos/filtros")).andExpect(status().isOk());
        mvc.perform(get("/api/usuarios/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/comentarios")).andExpect(status().isUnauthorized());
        // El login solo se publica con POST
        mvc.perform(get("/api/auth/login")).andExpect(status().isUnauthorized());
    }

    @Test
    void usuarioSinRolAdminRecibe403() throws Exception {
        String diego = token(mvc, mapper, "diego", "Gamer2026!");
        mvc.perform(get("/api/admin/usuarios").header(HttpHeaders.AUTHORIZATION, diego))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/usuarios/me").header(HttpHeaders.AUTHORIZATION, diego)).andExpect(status().isOk());
    }

    @Test
    void sinSesionNiLoginPorFormularioNiBasic() throws Exception {
        mvc.perform(post("/login").contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .content("username=ana&password=Gamer2026!"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/usuarios/me").header(HttpHeaders.AUTHORIZATION, "Basic YW5hOkdhbWVyMjAyNiE="))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist(HttpHeaders.WWW_AUTHENTICATE));
    }

    @Test
    void contrasenasConBcryptCosto12() {
        assertThat(encoder).isInstanceOf(BCryptPasswordEncoder.class);
        String hash = encoder.encode("Torneos2026x");
        assertThat(hash).startsWith("$2a$12$");
        assertThat(encoder.matches("Torneos2026x", hash)).isTrue();
        assertThat(new SecurityConfig(null).passwordEncoder().matches("otra", hash)).isFalse();
    }
}
