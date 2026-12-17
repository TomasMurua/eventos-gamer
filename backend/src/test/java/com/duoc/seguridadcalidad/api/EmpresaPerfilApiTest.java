package com.duoc.seguridadcalidad.api;

import static com.duoc.seguridadcalidad.api.ApoyoPruebas.desde;
import static com.duoc.seguridadcalidad.api.ApoyoPruebas.ipNueva;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

/** Cuentas de empresa y sus marcas, perfil con avisos, y renovacion y revocacion del JWT. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ScriptsBaseDeDatos.class)
class EmpresaPerfilApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper mapper;

    @Autowired
    UsuarioRepository usuarios;

    @Autowired
    PasswordEncoder encoder;

    String json(Object valor) throws Exception {
        return mapper.writeValueAsString(valor);
    }

    Map<String, Object> marca(String nombre, List<Long> eventos) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("marca", nombre);
        m.put("mensaje", "Sillas para jugar toda la noche");
        m.put("rubro", "Mobiliario");
        m.put("activo", true);
        m.put("enInicio", true);
        m.put("enBusqueda", true);
        m.put("enEventos", false);
        m.put("eventos", eventos);
        return m;
    }

    @Test
    void registroDeEmpresaSiempreQuedaConRolEmpresa() throws Exception {
        String username = ApoyoPruebas.nombreUnico("marca");
        Map<String, Object> cuenta = new LinkedHashMap<>();
        cuenta.put("nombre", "Sillas & Co. 2026");
        cuenta.put("username", username);
        cuenta.put("email", username + "@empresa.cl");
        cuenta.put("password", "Marcas2026xy");
        cuenta.put("rol", "ADMIN");
        mvc.perform(post("/api/auth/registro-empresa").with(desde(ipNueva())).contentType(MediaType.APPLICATION_JSON)
                        .content(json(cuenta)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("Sillas & Co. 2026"));
        // El campo "rol" del JSON se ignora
        assertThat(usuarios.findByUsername(username).orElseThrow().getRol())
                .isEqualTo("EMPRESA");
    }

    @Test
    void laEmpresaAdministraSoloSusMarcasYEllasSalenEnElSitio() throws Exception {
        Usuario empresa = ApoyoPruebas.crearUsuario(usuarios, encoder, "empresa", "EMPRESA");
        String token = ApoyoPruebas.token(mvc, mapper, empresa.getUsername(), ApoyoPruebas.CLAVE);
        String usuario = ApoyoPruebas.token(mvc, mapper, "ana", "Gamer2026!");
        String otraEmpresa = ApoyoPruebas.token(mvc, mapper, "neonbyte", "Gamer2026!");

        // Una persona (rol USER) no entra a la API de empresas
        mvc.perform(get("/api/empresa/marcas").header(HttpHeaders.AUTHORIZATION, usuario))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/empresa/marcas")).andExpect(status().isUnauthorized());

        String body = mvc.perform(post("/api/empresa/marcas").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content(json(marca("Silla Turbo", List.of(7L)))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eventos[0].id").value(7))
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(body).get("id").asLong();

        try {
            mvc.perform(get("/api/publicidad").param("seccion", "BUSQUEDA"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].marca", hasItem("Silla Turbo")));
            mvc.perform(get("/api/portada")).andExpect(jsonPath("$.banners[*].marca", hasItem("Silla Turbo")));
            mvc.perform(get("/api/eventos/7").header(HttpHeaders.AUTHORIZATION, usuario))
                    .andExpect(jsonPath("$.marcasPresentes[*].marca", hasItem("Silla Turbo")));

            // Otra empresa no ve ni cambia ni borra la marca: responde como si no existiera
            mvc.perform(get("/api/empresa/marcas/" + id).header(HttpHeaders.AUTHORIZATION, otraEmpresa))
                    .andExpect(status().isNotFound());
            mvc.perform(put("/api/empresa/marcas/" + id).header(HttpHeaders.AUTHORIZATION, otraEmpresa)
                            .contentType(MediaType.APPLICATION_JSON).content(json(marca("Robada", null))))
                    .andExpect(status().isNotFound());
            mvc.perform(delete("/api/empresa/marcas/" + id).header(HttpHeaders.AUTHORIZATION, otraEmpresa))
                    .andExpect(status().isNotFound());
            mvc.perform(get("/api/empresa/marcas").header(HttpHeaders.AUTHORIZATION, otraEmpresa))
                    .andExpect(jsonPath("$[*].marca", not(hasItem("Silla Turbo"))));

            // La duena la pausa: deja de salir en la busqueda
            Map<String, Object> pausada = marca("Silla Turbo", List.of());
            pausada.put("activo", false);
            mvc.perform(put("/api/empresa/marcas/" + id).header(HttpHeaders.AUTHORIZATION, token)
                            .contentType(MediaType.APPLICATION_JSON).content(json(pausada)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.activo").value(false));
            mvc.perform(get("/api/publicidad").param("seccion", "BUSQUEDA"))
                    .andExpect(jsonPath("$[*].marca", not(hasItem("Silla Turbo"))));
            mvc.perform(post("/api/empresa/marcas").header(HttpHeaders.AUTHORIZATION, token)
                            .contentType(MediaType.APPLICATION_JSON).content(json(marca("Fantasma", List.of(9999L)))))
                    .andExpect(status().isBadRequest());
        } finally {
            mvc.perform(delete("/api/empresa/marcas/" + id).header(HttpHeaders.AUTHORIZATION, token))
                    .andExpect(status().isNoContent());
        }
        mvc.perform(get("/api/empresa/marcas/" + id).header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/publicidad").param("seccion", "OTRA")).andExpect(status().isBadRequest());
    }

    @Test
    void perfilConAvatarAvisosYSinPoderCambiarElRol() throws Exception {
        Usuario u = ApoyoPruebas.crearUsuario(usuarios, encoder, "perfil", "USER");
        String token = ApoyoPruebas.token(mvc, mapper, u.getUsername(), ApoyoPruebas.CLAVE);
        Map<String, Object> cambio = new LinkedHashMap<>();
        cambio.put("nombre", "Jugadora Retro");
        cambio.put("juegosInteres", "Celeste, Super Mario World");
        cambio.put("avatar", "fantasma");
        cambio.put("notifEventos", true);
        cambio.put("notifComentarios", false);
        cambio.put("rol", "ADMIN");

        mvc.perform(put("/api/usuarios/me").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content(json(cambio)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avatar").value("fantasma"))
                .andExpect(jsonPath("$.rol").value("USER"));

        mvc.perform(get("/api/usuarios/me/avisos").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].tipo", not(hasItem("COMENTARIO"))));

        cambio.put("avatar", "https://otro.sitio/a.png");
        mvc.perform(put("/api/usuarios/me").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content(json(cambio)))
                .andExpect(status().isBadRequest());
        cambio.put("avatar", "control");
        cambio.put("nombre", "<script>alert(1)</script>");
        mvc.perform(put("/api/usuarios/me").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content(json(cambio)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").exists());
    }

    String renovar(String token) throws Exception {
        String body = mvc.perform(post("/api/auth/renovar").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + mapper.readTree(body).get("token").asString();
    }

    @Test
    void reusarUnTokenYaRenovadoCortaTodaLaSesion() throws Exception {
        Usuario u = ApoyoPruebas.crearUsuario(usuarios, encoder, "jwt", "USER");
        String original = ApoyoPruebas.token(mvc, mapper, u.getUsername(), ApoyoPruebas.CLAVE);
        String renovado = renovar(original);

        // Las peticiones que ya iban con el token anterior siguen funcionando unos segundos
        mvc.perform(get("/api/usuarios/me").header(HttpHeaders.AUTHORIZATION, original)).andExpect(status().isOk());
        mvc.perform(get("/api/usuarios/me").header(HttpHeaders.AUTHORIZATION, renovado)).andExpect(status().isOk());

        // Renovar otra vez con el token anterior es señal de que alguien lo copio: se corta la sesion completa
        mvc.perform(post("/api/auth/renovar").header(HttpHeaders.AUTHORIZATION, original))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/usuarios/me").header(HttpHeaders.AUTHORIZATION, renovado))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/usuarios/me").header(HttpHeaders.AUTHORIZATION, original))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void salirRevocaElTokenYLosQueSeRenovaronDesdeElMismoLogin() throws Exception {
        Usuario u = ApoyoPruebas.crearUsuario(usuarios, encoder, "salir", "USER");
        String original = ApoyoPruebas.token(mvc, mapper, u.getUsername(), ApoyoPruebas.CLAVE);
        String renovado = renovar(original);

        mvc.perform(post("/api/auth/salir").header(HttpHeaders.AUTHORIZATION, renovado))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/usuarios/me").header(HttpHeaders.AUTHORIZATION, renovado))
                .andExpect(status().isUnauthorized());
        // El token anterior todavia estaba en su gracia, pero tambien queda fuera
        mvc.perform(get("/api/usuarios/me").header(HttpHeaders.AUTHORIZATION, original))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/renovar")).andExpect(status().isUnauthorized());
        // Otro login de la misma persona no se ve afectado
        String otro = ApoyoPruebas.token(mvc, mapper, u.getUsername(), ApoyoPruebas.CLAVE);
        mvc.perform(get("/api/usuarios/me").header(HttpHeaders.AUTHORIZATION, otro)).andExpect(status().isOk());
    }
}
