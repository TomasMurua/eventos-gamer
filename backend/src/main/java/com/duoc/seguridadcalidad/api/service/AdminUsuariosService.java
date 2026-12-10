package com.duoc.seguridadcalidad.api.service;

import com.duoc.seguridadcalidad.api.dto.ActualizarUsuarioRequest;
import com.duoc.seguridadcalidad.api.dto.NuevoUsuarioRequest;
import com.duoc.seguridadcalidad.api.dto.UsuarioAdminDto;
import com.duoc.seguridadcalidad.api.error.ConflictoException;
import com.duoc.seguridadcalidad.api.error.SolicitudInvalidaException;
import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Gestion de cuentas desde el panel de administracion: listar, crear usuarios o administradores, editar datos,
 * cambiar el rol, activar o desactivar y asignar una contrasena nueva. Las cuentas no se borran: se desactivan,
 * asi se conservan sus eventos y comentarios, y el usuario de la base de datos no necesita permiso de DELETE.
 */
@Service
public class AdminUsuariosService {

    private static final Logger log = LoggerFactory.getLogger("seguridad");
    static final String ROL_ADMIN = "ADMIN";
    static final String CAMBIADA_POR_OTRO =
            "Otra persona cambió esta cuenta mientras la editabas. Revisa los datos actuales y vuelve a guardar.";

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;

    public AdminUsuariosService(UsuarioRepository usuarios, PasswordEncoder passwordEncoder) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
    }

    /** Todas las cuentas, o las que contienen el texto buscado en el usuario, el correo o el nombre. */
    @Transactional(readOnly = true)
    public List<UsuarioAdminDto> listar(String texto) {
        List<Usuario> lista = texto == null || texto.isBlank() ? usuarios.findAllByOrderByIdAsc()
                : usuarios.buscar("%" + escaparLike(texto.trim().toLowerCase(Locale.ROOT)) + "%");
        return lista.stream().map(UsuarioAdminDto::de).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioAdminDto obtener(Long id) {
        return UsuarioAdminDto.de(buscar(id));
    }

    @Transactional
    public UsuarioAdminDto crear(NuevoUsuarioRequest r, String adminUsername) {
        String username = r.username().trim();
        String email = normalizarCorreo(r.email());
        String nombre = normalizarNombre(r.nombre());
        RegistroService.validarClave(r.password(), username, email);
        if (usuarios.existsByUsernameIgnoreCaseOrEmailIgnoreCase(username, email)) {
            throw new ConflictoException(RegistroService.YA_REGISTRADO);
        }
        Usuario nuevo;
        try {
            nuevo = usuarios.saveAndFlush(
                    new Usuario(username, email, nombre, passwordEncoder.encode(r.password()), r.rol()));
        } catch (DataIntegrityViolationException e) {
            throw new ConflictoException(RegistroService.YA_REGISTRADO);
        }
        log.info("Cuenta creada por administrador: admin={} cuenta={} rol={}", adminUsername, username, r.rol());
        return UsuarioAdminDto.de(nuevo);
    }

    /**
     * Cambia nombre, correo, rol y estado. Un administrador no puede quitarse el rol ni desactivarse a si mismo,
     * y siempre debe quedar al menos un administrador activo. Si la cuenta cambio desde que el administrador la
     * abrio (otra version), responde 409: asi un formulario viejo no reactiva una cuenta que otro desactivo.
     */
    @Transactional
    public UsuarioAdminDto actualizar(Long id, ActualizarUsuarioRequest r, String adminUsername) {
        Usuario admin = usuarios.findByUsername(adminUsername).orElseThrow(() -> new AccessDeniedException("sin usuario"));
        Usuario cuenta = buscar(id);
        if (cuenta.getVersion() != r.version()) {
            throw new ConflictoException(CAMBIADA_POR_OTRO);
        }
        String email = normalizarCorreo(r.email());
        boolean activo = r.activo();
        boolean quitaAdministrador = cuenta.esAdmin() && cuenta.isActivo() && (!ROL_ADMIN.equals(r.rol()) || !activo);

        if (quitaAdministrador && cuenta.getId().equals(admin.getId())) {
            throw new SolicitudInvalidaException(
                    "No puedes quitarte el rol de administrador ni desactivar tu propia cuenta");
        }
        if (quitaAdministrador && usuarios.bloquearAdministradoresActivos().size() <= 1) {
            throw new ConflictoException("Debe quedar al menos un administrador activo");
        }
        if (usuarios.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ConflictoException("El correo ya está registrado en otra cuenta");
        }

        List<String> cambios = new ArrayList<>();
        if (!cuenta.getRol().equals(r.rol())) {
            cambios.add("rol " + cuenta.getRol() + "->" + r.rol());
        }
        if (cuenta.isActivo() != activo) {
            cambios.add(activo ? "activada" : "desactivada");
        }
        if (!cuenta.getEmail().equals(email)) {
            cambios.add("correo");
        }
        String nombre = normalizarNombre(r.nombre());
        if (!cuenta.getNombre().equals(nombre)) {
            cambios.add("nombre");
        }
        cuenta.setNombre(nombre);
        cuenta.setEmail(email);
        cuenta.setRol(r.rol());
        cuenta.setActivo(activo);
        try {
            usuarios.saveAndFlush(cuenta);
        } catch (ObjectOptimisticLockingFailureException e) {
            throw new ConflictoException(CAMBIADA_POR_OTRO);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictoException("El correo ya está registrado en otra cuenta");
        }
        log.info("Cuenta modificada por administrador: admin={} cuenta={} cambios={}", adminUsername,
                cuenta.getUsername(), cambios.isEmpty() ? "ninguno" : String.join(", ", cambios));
        return UsuarioAdminDto.de(cuenta);
    }

    /** Asigna una contrasena nueva. Los tokens emitidos antes del cambio dejan de servir. */
    @Transactional
    public void cambiarClave(Long id, String password, String adminUsername) {
        Usuario cuenta = buscar(id);
        RegistroService.validarClave(password, cuenta.getUsername(), cuenta.getEmail());
        cuenta.cambiarClave(passwordEncoder.encode(password), LocalDateTime.now(ZoneOffset.UTC));
        log.info("Contrasena cambiada por administrador: admin={} cuenta={}", adminUsername, cuenta.getUsername());
    }

    private Usuario buscar(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    static String normalizarCorreo(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    static String normalizarNombre(String nombre) {
        return nombre.trim().replaceAll("\\s+", " ");
    }

    /** El texto buscado se usa tal cual: % y _ no funcionan como comodines (el escape es "!"). */
    static String escaparLike(String texto) {
        return texto.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
