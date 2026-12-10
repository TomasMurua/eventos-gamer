package com.duoc.seguridadcalidad.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.ObjectMapper;

/**
 * Utilidades compartidas por las pruebas de integracion. La base H2 y los limitadores en memoria son los
 * mismos para todas las clases, por eso cada prueba usa IPs y usuarios propios.
 */
public final class ApoyoPruebas {

    /** Clave de los usuarios creados por las pruebas (cumple la politica de contrasenas). */
    public static final String CLAVE = "Pruebas2026x";

    private static final AtomicInteger IPS = new AtomicInteger();
    private static final AtomicInteger NOMBRES = new AtomicInteger();
    private static volatile String hashClave;

    private ApoyoPruebas() {
    }

    /** IP distinta en cada llamada, para no chocar con los bloqueos por IP del login y del registro. */
    public static String ipNueva() {
        int n = IPS.incrementAndGet();
        return "10.77." + (n / 250) + "." + (n % 250 + 1);
    }

    public static RequestPostProcessor desde(String ip) {
        return r -> {
            r.setRemoteAddr(ip);
            return r;
        };
    }

    /** Nombre de usuario que no se repite entre pruebas. */
    public static String nombreUnico(String prefijo) {
        return prefijo + "-" + Long.toString(System.nanoTime(), 36) + NOMBRES.incrementAndGet();
    }

    /** Inicia sesion desde una IP nueva y devuelve el header Authorization completo. */
    public static String token(MockMvc mvc, ObjectMapper mapper, String usuario, String clave) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .with(desde(ipNueva()))
                        .content("{\"username\":\"" + usuario + "\",\"password\":\"" + clave + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + mapper.readTree(body).get("token").asString();
    }

    public static String tokenAdmin(MockMvc mvc, ObjectMapper mapper) throws Exception {
        return token(mvc, mapper, "admin", "AdminPruebas2026!");
    }

    /** Crea una cuenta propia de la prueba con la clave CLAVE (el hash se calcula una sola vez). */
    public static Usuario crearUsuario(UsuarioRepository usuarios, PasswordEncoder encoder, String prefijo,
                                       String rol) {
        if (hashClave == null) {
            hashClave = encoder.encode(CLAVE);
        }
        String username = nombreUnico(prefijo);
        return usuarios.saveAndFlush(new Usuario(username, username + "@pruebas.cl", "Cuenta de prueba",
                hashClave, rol));
    }
}
