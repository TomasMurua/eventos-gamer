package com.duoc.seguridadcalidad.api.controller;

import static com.duoc.seguridadcalidad.api.ApoyoPruebas.CLAVE;
import static com.duoc.seguridadcalidad.api.ApoyoPruebas.crearUsuario;
import static com.duoc.seguridadcalidad.api.ApoyoPruebas.token;
import static com.duoc.seguridadcalidad.api.ApoyoPruebas.tokenAdmin;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.duoc.seguridadcalidad.api.ScriptsBaseDeDatos;
import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;

/** Denuncias de comentarios y cola de moderacion (/api/admin/comentarios). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ScriptsBaseDeDatos.class)
class ModeracionControllerTest {

    /** Evento de los datos iniciales que no revisan las otras pruebas. */
    static final long EVENTO = 6;

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper mapper;

    @Autowired
    UsuarioRepository usuarios;

    @Autowired
    PasswordEncoder encoder;

    @Autowired
    JdbcTemplate jdbc;

    String usuarioNuevo(String prefijo) throws Exception {
        return token(mvc, mapper, crearUsuario(usuarios, encoder, prefijo, "USER").getUsername(), CLAVE);
    }

    /** Cuenta creada hace una semana: sus denuncias cuentan para ocultar un comentario. */
    String usuarioAntiguo(String prefijo) throws Exception {
        Usuario cuenta = crearUsuario(usuarios, encoder, prefijo, "USER");
        jdbc.update("UPDATE usuarios SET creado_en = ? WHERE id = ?", LocalDateTime.now().minusWeeks(1), cuenta.getId());
        return token(mvc, mapper, cuenta.getUsername(), CLAVE);
    }

    long comentar(String token, String texto, String estadoEsperado) throws Exception {
        String body = mvc.perform(post("/api/eventos/{id}/comentarios", EVENTO).header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(Map.of("texto", texto))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value(estadoEsperado))
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(body).get("id").asLong();
    }

    ResultActions denunciar(String token, long comentario, String motivo) throws Exception {
        return mvc.perform(post("/api/eventos/{id}/comentarios/{c}/denuncias", EVENTO, comentario)
                .header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"motivo\":" + (motivo == null ? "null" : "\"" + motivo + "\"") + "}"));
    }

    ResultActions cola(String token, String vista) throws Exception {
        return mvc.perform(get("/api/admin/comentarios").param("vista", vista).header(HttpHeaders.AUTHORIZATION, token));
    }

    @Test
    void tresDenunciasOcultanElComentarioYElAdminLoAprueba() throws Exception {
        String autor = usuarioNuevo("autor");
        String uno = usuarioAntiguo("denuncia");
        String dos = usuarioAntiguo("denuncia");
        String tres = usuarioAntiguo("denuncia");
        String admin = tokenAdmin(mvc, mapper);
        long id = comentar(autor, "Buen evento, nos vemos en la fila de inscripcion", "PUBLICADO");

        // Los otros usuarios lo ven como denunciable; el autor no
        mvc.perform(get("/api/eventos/{id}", EVENTO).header(HttpHeaders.AUTHORIZATION, uno))
                .andExpect(jsonPath("$.comunidad.comentarios[?(@.id == " + id + ")].denunciable").value(true));
        mvc.perform(get("/api/eventos/{id}", EVENTO).header(HttpHeaders.AUTHORIZATION, autor))
                .andExpect(jsonPath("$.comunidad.comentarios[?(@.id == " + id + ")].denunciable").value(false));

        denunciar(uno, id, "OFENSIVO").andExpect(status().isCreated()).andExpect(jsonPath("$.comentarioOculto").value(false));
        denunciar(uno, id, "SPAM").andExpect(status().isConflict());
        denunciar(autor, id, "OTRO").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("No puedes denunciar tu propio comentario"));
        denunciar(dos, id, null).andExpect(status().isBadRequest());
        denunciar(dos, id, "SPAM").andExpect(status().isCreated()).andExpect(jsonPath("$.comentarioOculto").value(false));
        // Un comentario de otro evento no se puede denunciar por este
        mvc.perform(post("/api/eventos/{id}/comentarios/{c}/denuncias", 7, id).header(HttpHeaders.AUTHORIZATION, tres)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"SPAM\"}"))
                .andExpect(status().isNotFound());

        cola(admin, "DENUNCIADOS").andExpect(status().isOk())
                .andExpect(jsonPath("$.vista").value("DENUNCIADOS"))
                .andExpect(jsonPath("$.comentarios[?(@.id == " + id + ")].totalDenuncias").value(2))
                .andExpect(jsonPath("$.comentarios[?(@.id == " + id + ")].denuncias.OFENSIVO").value(1));

        // Una cuenta recien creada puede denunciar, pero su denuncia no cuenta para ocultar
        denunciar(usuarioNuevo("recien"), id, "SPAM").andExpect(status().isCreated())
                .andExpect(jsonPath("$.comentarioOculto").value(false));
        denunciar(tres, id, "OFENSIVO").andExpect(status().isCreated()).andExpect(jsonPath("$.comentarioOculto").value(true));
        // Oculto: ya no se puede denunciar y los demas no lo ven
        denunciar(usuarioNuevo("tarde"), id, "OFENSIVO").andExpect(status().isNotFound());
        mvc.perform(get("/api/eventos/{id}", EVENTO).header(HttpHeaders.AUTHORIZATION, uno))
                .andExpect(jsonPath("$.comunidad.comentarios[*].id", not(hasItem((int) id))));
        cola(admin, "PENDIENTES").andExpect(status().isOk())
                .andExpect(jsonPath("$.comentarios[?(@.id == " + id + ")].motivoRevision")
                        .value("Ocultado por 3 denuncias de usuarios"));

        mvc.perform(post("/api/admin/comentarios/{id}/aprobar", id).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNoContent());
        // Aprobado: vuelve a verse y sus denuncias se descartan
        mvc.perform(get("/api/eventos/{id}", EVENTO).header(HttpHeaders.AUTHORIZATION, uno))
                .andExpect(jsonPath("$.comunidad.comentarios[*].id", hasItem((int) id)));
        cola(admin, "DENUNCIADOS").andExpect(jsonPath("$.comentarios[*].id", not(hasItem((int) id))));
        cola(admin, "PENDIENTES").andExpect(jsonPath("$.comentarios[*].id", not(hasItem((int) id))));
    }

    @Test
    void elFiltroRetieneYElAdminRechazaOElimina() throws Exception {
        String autor = usuarioNuevo("filtro");
        String otro = usuarioNuevo("lector");
        String admin = tokenAdmin(mvc, mapper);

        long insulto = comentar(autor, "Que 1d10t4aaa el que organizo esto", "PENDIENTE");
        long telefono = comentar(autor, "Escribanme al +56 9 8765 4321 para ir juntos", "PENDIENTE");

        // El autor ve su comentario en revision; los demas no
        mvc.perform(get("/api/eventos/{id}", EVENTO).header(HttpHeaders.AUTHORIZATION, autor))
                .andExpect(jsonPath("$.comunidad.comentarios[?(@.id == " + insulto + ")].estado").value("PENDIENTE"));
        mvc.perform(get("/api/eventos/{id}", EVENTO).header(HttpHeaders.AUTHORIZATION, otro))
                .andExpect(jsonPath("$.comunidad.comentarios[*].id", not(hasItem((int) insulto))));

        cola(admin, "PENDIENTES").andExpect(status().isOk())
                .andExpect(jsonPath("$.comentarios[?(@.id == " + insulto + ")].motivoRevision")
                        .value("Filtro automático: posible lenguaje ofensivo"))
                .andExpect(jsonPath("$.comentarios[?(@.id == " + telefono + ")].motivoRevision")
                        .value("Filtro automático: posibles datos personales (RUT o teléfono)"));

        mvc.perform(post("/api/admin/comentarios/{id}/rechazar", insulto).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNoContent());
        cola(admin, "RECHAZADOS").andExpect(status().isOk())
                .andExpect(jsonPath("$.comentarios[?(@.id == " + insulto + ")].moderadoPor").value("admin"))
                .andExpect(jsonPath("$.comentarios[?(@.id == " + insulto + ")].estado").value("RECHAZADO"));
        // Rechazado: ni el autor lo ve
        mvc.perform(get("/api/eventos/{id}", EVENTO).header(HttpHeaders.AUTHORIZATION, autor))
                .andExpect(jsonPath("$.comunidad.comentarios[*].id", not(hasItem((int) insulto))));

        mvc.perform(delete("/api/admin/comentarios/{id}", telefono).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/admin/comentarios/{id}/aprobar", telefono).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/admin/comentarios/{id}/rechazar", 987654).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/admin/comentarios/{id}", 987654).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNotFound());
    }

    @Test
    void colaPorDefectoYSoloParaAdmin() throws Exception {
        mvc.perform(get("/api/admin/comentarios").header(HttpHeaders.AUTHORIZATION, tokenAdmin(mvc, mapper)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vista").value("PENDIENTES"))
                .andExpect(jsonPath("$.pendientes").isNumber())
                .andExpect(jsonPath("$.denunciados").isNumber())
                .andExpect(jsonPath("$.rechazados").isNumber());
        String usuario = usuarioNuevo("curioso");
        mvc.perform(get("/api/admin/comentarios").header(HttpHeaders.AUTHORIZATION, usuario))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/comentarios/{id}/aprobar", 1).header(HttpHeaders.AUTHORIZATION, usuario))
                .andExpect(status().isForbidden());
    }
}
