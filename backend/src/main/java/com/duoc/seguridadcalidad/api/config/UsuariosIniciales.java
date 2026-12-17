package com.duoc.seguridadcalidad.api.config;

import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ajusta las contrasenas de los usuarios de prueba con las variables de entorno (si estan definidas)
 * y crea el administrador "llam" solo cuando APP_PASSWORD_LLAM existe, para que su clave nunca
 * quede escrita en el codigo ni en los scripts de la base de datos.
 */
@Component
public class UsuariosIniciales implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(UsuariosIniciales.class);

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final String passwordUsuario;
    private final String passwordAdmin;
    private final String passwordLlam;

    public UsuariosIniciales(UsuarioRepository usuarios, PasswordEncoder passwordEncoder,
                             @Value("${app.usuarios.password-usuario:}") String passwordUsuario,
                             @Value("${app.usuarios.password-admin:}") String passwordAdmin,
                             @Value("${app.usuarios.password-llam:}") String passwordLlam) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.passwordUsuario = passwordUsuario;
        this.passwordAdmin = passwordAdmin;
        this.passwordLlam = passwordLlam;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        actualizar("ana", passwordUsuario);
        actualizar("diego", passwordUsuario);
        actualizar("neonbyte", passwordUsuario);
        if (passwordAdmin.isBlank()) {
            log.warn("APP_PASSWORD_ADMIN no esta definida: la cuenta admin no podra iniciar sesion");
        }
        actualizar("admin", passwordAdmin);
        if (!passwordLlam.isBlank()) {
            Usuario llam = usuarios.findByUsername("llam").orElseGet(() -> usuarios.save(
                    new Usuario("llam", "llam@eventosgamer.cl", "llam", "", "ADMIN")));
            asignar(llam, passwordLlam);
        }
    }

    private void actualizar(String username, String password) {
        if (password.isBlank()) {
            return;
        }
        usuarios.findByUsername(username).ifPresent(u -> asignar(u, password));
    }

    /**
     * La clave del entorno solo se usa mientras nadie la haya cambiado desde el panel de administracion. Si un
     * administrador asigno otra (por ejemplo porque la del entorno se filtro), reiniciar no la deshace.
     */
    private void asignar(Usuario u, String password) {
        if (u.getClaveCambiadaEn() != null) {
            log.info("La clave de {} se cambio desde el panel: no se usa la del entorno", u.getUsername());
            return;
        }
        // Si ya tiene esa clave no se recodifica: cada arranque cambiaria el hash y la version de la cuenta
        if (u.getPasswordHash() != null && passwordEncoder.matches(password, u.getPasswordHash())) {
            return;
        }
        u.setPasswordHash(passwordEncoder.encode(password));
    }
}
