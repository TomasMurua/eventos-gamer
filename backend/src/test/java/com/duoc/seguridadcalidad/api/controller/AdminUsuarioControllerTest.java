package com.duoc.seguridadcalidad.api.controller;

import static com.duoc.seguridadcalidad.api.ApoyoPruebas.CLAVE;
import static com.duoc.seguridadcalidad.api.ApoyoPruebas.crearUsuario;
import static com.duoc.seguridadcalidad.api.ApoyoPruebas.desde;
import static com.duoc.seguridadcalidad.api.ApoyoPruebas.ipNueva;
import static com.duoc.seguridadcalidad.api.ApoyoPruebas.nombreUnico;
import static com.duoc.seguridadcalidad.api.ApoyoPruebas.token;
import static com.duoc.seguridadcalidad.api.ApoyoPruebas.tokenAdmin;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.duoc.seguridadcalidad.api.ScriptsBaseDeDatos;
import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;
import java.util.LinkedHashMap;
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
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;

/** Gestion de cuentas desde el panel de administracion (/api/admin/usuarios). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ScriptsBaseDeDatos.class)
class AdminUsuarioControllerTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper mapper;

    @Autowired
    UsuarioRepository usuarios;

    @Autowired
    PasswordEncoder encoder;

    Map<String, Object> cambios(String nombre, String email, String rol, boolean activo) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("nombre", nombre);
        m.put("email", email);
        m.put("rol", rol);
        m.put("activo", activo);
        return m;
    }

    /** Sin version explicita se envia la actual, como hace el formulario recien abierto. */
    ResultActions actualizar(String token, long id, Map<String, Object> cuerpo) throws Exception {
        cuerpo.putIfAbsent("version", usuarios.findById(id).map(Usuario::getVersion).orElse(0L));
        return mvc.perform(put("/api/admin/usuarios/{id}", id).header(HttpHeaders.AUTHORIZATION, token)
                .contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(cuerpo)));
    }

    ResultActions login(String usuario, String clave) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).with(desde(ipNueva()))
                .content("{\"username\":\"" + usuario + "\",\"password\":\"" + clave + "\"}"));
    }

    @Test
    void listaYBuscaSinUsarComodines() throws Exception {
        String admin = tokenAdmin(mvc, mapper);
        mvc.perform(get("/api/admin/usuarios").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].username", hasItem("ana")))
                .andExpect(jsonPath("$[*].username", hasItem("admin")));
        mvc.perform(get("/api/admin/usuarios").param("q", "  ANA@EVENTOS ").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].username").value("ana"))
                // El panel nunca devuelve el hash de la contrasena
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
        // % y _ se buscan como texto, no como comodines de LIKE
        mvc.perform(get("/api/admin/usuarios").param("q", "%").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/admin/usuarios").param("q", "_").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        // Texto demasiado largo
        mvc.perform(get("/api/admin/usuarios").param("q", "x".repeat(61)).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Hay parámetros inválidos"));
    }

    @Test
    void obtieneUnaCuentaOResponde404() throws Exception {
        String admin = tokenAdmin(mvc, mapper);
        Usuario ana = usuarios.findByUsername("ana").orElseThrow();
        mvc.perform(get("/api/admin/usuarios/{id}", ana.getId()).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@eventosgamer.cl"))
                .andExpect(jsonPath("$.activo").value(true));
        mvc.perform(get("/api/admin/usuarios/{id}", 987654).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNotFound());
    }

    @Test
    void soloAdminPuedeEntrar() throws Exception {
        mvc.perform(get("/api/admin/usuarios")).andExpect(status().isUnauthorized());
        String ana = token(mvc, mapper, "ana", "Gamer2026!");
        mvc.perform(post("/api/admin/usuarios").header(HttpHeaders.AUTHORIZATION, ana)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void creaCuentasConLasReglasDelRegistro() throws Exception {
        String admin = tokenAdmin(mvc, mapper);
        String username = nombreUnico("nuevo");
        Map<String, Object> cuenta = new LinkedHashMap<>();
        cuenta.put("nombre", "  Nueva   Moderadora ");
        cuenta.put("username", username);
        cuenta.put("email", username.toUpperCase() + "@Pruebas.CL");
        cuenta.put("password", CLAVE);
        cuenta.put("rol", "ADMIN");
        mvc.perform(post("/api/admin/usuarios").header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(cuenta)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.nombre").value("Nueva Moderadora"))
                .andExpect(jsonPath("$.email").value(username + "@pruebas.cl"))
                .andExpect(jsonPath("$.rol").value("ADMIN"));
        // La cuenta nueva puede iniciar sesion y entra como ADMIN
        login(username, CLAVE).andExpect(status().isOk()).andExpect(jsonPath("$.rol").value("ADMIN"));

        // Mismo usuario otra vez: 409
        mvc.perform(post("/api/admin/usuarios").header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(cuenta)))
                .andExpect(status().isConflict());
        // Clave que contiene el nombre de usuario: 400
        cuenta.put("username", nombreUnico("otro"));
        cuenta.put("email", "otro-" + username + "@pruebas.cl");
        cuenta.put("password", "Xx1" + cuenta.get("username"));
        mvc.perform(post("/api/admin/usuarios").header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(cuenta)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La contraseña no puede contener tu nombre de usuario ni tu correo"));
        // Rol inventado: error de validacion por campo
        cuenta.put("password", CLAVE);
        cuenta.put("rol", "ROOT");
        mvc.perform(post("/api/admin/usuarios").header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(cuenta)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.rol").value("debe ser USER, ADMIN o EMPRESA"));
    }

    @Test
    void editaDatosRolYEstado() throws Exception {
        String admin = tokenAdmin(mvc, mapper);
        Usuario cuenta = crearUsuario(usuarios, encoder, "editar", "USER");
        String suyo = token(mvc, mapper, cuenta.getUsername(), CLAVE);

        // Sin cambios: responde igual
        actualizar(admin, cuenta.getId(), cambios(cuenta.getNombre(), cuenta.getEmail(), "USER", true))
                .andExpect(status().isOk());

        actualizar(admin, cuenta.getId(), cambios(" Nombre   Editado ", "EDITADO-" + cuenta.getEmail().toUpperCase(),
                "ADMIN", true))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Nombre Editado"))
                .andExpect(jsonPath("$.email").value("editado-" + cuenta.getEmail()))
                .andExpect(jsonPath("$.rol").value("ADMIN"));
        // El rol se lee de la base de datos en cada peticion: el mismo token ya entra al panel
        mvc.perform(get("/api/admin/usuarios").header(HttpHeaders.AUTHORIZATION, suyo)).andExpect(status().isOk());

        // Otro administrador le quita el rol y lo desactiva (quedan mas administradores activos)
        actualizar(admin, cuenta.getId(), cambios("Nombre Editado", "editado-" + cuenta.getEmail(), "USER", false))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));
        // La cuenta desactivada no puede usar su token ni iniciar sesion
        mvc.perform(get("/api/usuarios/me").header(HttpHeaders.AUTHORIZATION, suyo))
                .andExpect(status().isUnauthorized());
        login(cuenta.getUsername(), CLAVE).andExpect(status().isUnauthorized());

        // Se reactiva
        actualizar(admin, cuenta.getId(), cambios("Nombre Editado", "editado-" + cuenta.getEmail(), "USER", true))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(true));
        login(cuenta.getUsername(), CLAVE).andExpect(status().isOk());

        actualizar(admin, 987654, cambios("Nadie", "nadie@pruebas.cl", "USER", true))
                .andExpect(status().isNotFound());
    }

    @Test
    void unFormularioViejoNoPisaElCambioDeOtroAdministrador() throws Exception {
        String admin = tokenAdmin(mvc, mapper);
        Usuario cuenta = crearUsuario(usuarios, encoder, "version", "USER");
        long vista = usuarios.findById(cuenta.getId()).orElseThrow().getVersion();

        // Un administrador desactiva la cuenta
        Map<String, Object> desactivar = cambios(cuenta.getNombre(), cuenta.getEmail(), "USER", false);
        desactivar.put("version", vista);
        actualizar(admin, cuenta.getId(), desactivar).andExpect(status().isOk());

        // Otro, con el formulario abierto antes, cambia el nombre: su formulario dice "activa" y no puede reactivarla
        Map<String, Object> viejo = cambios("Nombre Nuevo", cuenta.getEmail(), "USER", true);
        viejo.put("version", vista);
        actualizar(admin, cuenta.getId(), viejo)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(containsString("Otra persona cambió esta cuenta")));
        assertThat(usuarios.findById(cuenta.getId()).orElseThrow().isActivo()).isFalse();
    }

    @Test
    void noPermiteCorreoRepetidoNiDatosInvalidos() throws Exception {
        String admin = tokenAdmin(mvc, mapper);
        Usuario cuenta = crearUsuario(usuarios, encoder, "correo", "USER");
        actualizar(admin, cuenta.getId(), cambios("Cuenta", "ANA@eventosgamer.cl", "USER", true))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El correo ya está registrado en otra cuenta"));
        Map<String, Object> invalido = cambios("<script>", "no-es-correo", "USER", true);
        invalido.remove("activo");
        actualizar(admin, cuenta.getId(), invalido)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").exists())
                .andExpect(jsonPath("$.errores.email").exists())
                .andExpect(jsonPath("$.errores.activo").exists());
    }

    @Test
    void unAdministradorNoSeQuitaElRolNiSeDesactiva() throws Exception {
        Usuario propio = crearUsuario(usuarios, encoder, "jefe", "ADMIN");
        String suyo = token(mvc, mapper, propio.getUsername(), CLAVE);
        actualizar(suyo, propio.getId(), cambios("Jefe", propio.getEmail(), "USER", true))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje")
                        .value("No puedes quitarte el rol de administrador ni desactivar tu propia cuenta"));
        actualizar(suyo, propio.getId(), cambios("Jefe", propio.getEmail(), "ADMIN", false))
                .andExpect(status().isBadRequest());
        // Si puede cambiar su propio nombre
        actualizar(suyo, propio.getId(), cambios("Jefe Renombrado", propio.getEmail(), "ADMIN", true))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Jefe Renombrado"));
    }

    @Test
    void cambioDeClaveInvalidaLosTokensAnteriores() throws Exception {
        String admin = tokenAdmin(mvc, mapper);
        Usuario cuenta = crearUsuario(usuarios, encoder, "clave", "USER");
        String anterior = token(mvc, mapper, cuenta.getUsername(), CLAVE);
        mvc.perform(get("/api/usuarios/me").header(HttpHeaders.AUTHORIZATION, anterior)).andExpect(status().isOk());

        // Clave debil o que contiene el nombre de usuario
        mvc.perform(put("/api/admin/usuarios/{id}/clave", cuenta.getId()).header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"solominusculas\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/admin/usuarios/{id}/clave", cuenta.getId()).header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"corta\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.password").exists());

        // Se espera al segundo siguiente: el token guarda la hora de emision en segundos
        Thread.sleep(1100);
        mvc.perform(put("/api/admin/usuarios/{id}/clave", cuenta.getId()).header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"OtraClave2027z\"}"))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/usuarios/me").header(HttpHeaders.AUTHORIZATION, anterior))
                .andExpect(status().isUnauthorized());
        login(cuenta.getUsername(), CLAVE).andExpect(status().isUnauthorized());
        // El token emitido en el mismo segundo del cambio no sirve; desde el segundo siguiente si
        Thread.sleep(1100);
        String nuevo = token(mvc, mapper, cuenta.getUsername(), "OtraClave2027z");
        mvc.perform(get("/api/usuarios/me").header(HttpHeaders.AUTHORIZATION, nuevo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(cuenta.getUsername()));

        mvc.perform(put("/api/admin/usuarios/{id}/clave", 987654).header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"OtraClave2027z\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/usuarios").param("q", cuenta.getUsername()).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$[*].username", not(hasItem("ana"))));
    }
}
