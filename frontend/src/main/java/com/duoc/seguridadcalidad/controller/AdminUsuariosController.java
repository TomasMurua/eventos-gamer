package com.duoc.seguridadcalidad.controller;

import com.duoc.seguridadcalidad.backend.BackendClient;
import com.duoc.seguridadcalidad.backend.Dtos.UsuarioAdmin;
import com.duoc.seguridadcalidad.backend.RechazoBackendException;
import com.duoc.seguridadcalidad.controller.form.CambioClaveForm;
import com.duoc.seguridadcalidad.controller.form.UsuarioEdicionForm;
import com.duoc.seguridadcalidad.controller.form.UsuarioNuevoForm;
import com.duoc.seguridadcalidad.security.SesionUsuario;
import jakarta.validation.Valid;
import java.util.Set;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Solo ADMIN (regla /admin/** en WebSecurityConfig): gestion de usuarios y administradores. La API vuelve a
 * validar el rol y las reglas (no quitarse el rol a uno mismo, dejar al menos un administrador activo).
 */
@Controller
@RequestMapping("/admin/usuarios")
public class AdminUsuariosController {

    private static final Set<String> CAMPOS_NUEVO = Set.of("nombre", "username", "email", "password", "rol");
    private static final Set<String> CAMPOS_EDICION = Set.of("nombre", "email", "rol", "activo");
    private static final String AVISO = "aviso";
    private static final String ERROR_GENERAL = "errorGeneral";
    private static final String VISTA_EDITAR = "admin/usuario-editar";
    private static final String VISTA_NUEVO = "admin/usuario-nuevo";

    private final BackendClient backend;

    public AdminUsuariosController(BackendClient backend) {
        this.backend = backend;
    }

    @GetMapping
    public String listar(@RequestParam(defaultValue = "") String q, @AuthenticationPrincipal SesionUsuario sesion,
                         Model model) {
        String busqueda = q.length() > 60 ? q.substring(0, 60) : q;
        model.addAttribute("usuarios", backend.usuarios(busqueda, sesion.token()));
        model.addAttribute("q", busqueda);
        return "admin/usuarios";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("form", new UsuarioNuevoForm());
        return VISTA_NUEVO;
    }

    @PostMapping
    public String crear(@Valid @ModelAttribute("form") UsuarioNuevoForm form, BindingResult resultado,
                        @AuthenticationPrincipal SesionUsuario sesion, Model model, RedirectAttributes redirect) {
        if (form.getPassword() != null && !form.getPassword().equals(form.getConfirmacion())) {
            resultado.rejectValue("confirmacion", "distinta", "Las contraseñas no coinciden");
        }
        if (!resultado.hasErrors()) {
            try {
                UsuarioAdmin creado = backend.crearUsuario(form.paraApi(), sesion.token());
                redirect.addFlashAttribute(AVISO, "Se creó la cuenta @" + creado.username() + ".");
                return "redirect:/admin/usuarios";
            } catch (RechazoBackendException e) {
                rechazos(e, resultado, CAMPOS_NUEVO, model);
            }
        }
        form.setPassword(null);
        form.setConfirmacion(null);
        return VISTA_NUEVO;
    }

    @GetMapping("/{id}")
    public String editar(@PathVariable Long id, @AuthenticationPrincipal SesionUsuario sesion, Model model) {
        UsuarioAdmin cuenta = backend.usuario(id, sesion.token());
        model.addAttribute("cuenta", cuenta);
        model.addAttribute("form", UsuarioEdicionForm.de(cuenta));
        model.addAttribute("clave", new CambioClaveForm());
        return VISTA_EDITAR;
    }

    @PostMapping("/{id}")
    public String actualizar(@PathVariable Long id, @Valid @ModelAttribute("form") UsuarioEdicionForm form,
                             BindingResult resultado, @AuthenticationPrincipal SesionUsuario sesion, Model model,
                             RedirectAttributes redirect) {
        if (!resultado.hasErrors()) {
            try {
                UsuarioAdmin cuenta = backend.actualizarUsuario(id, form.paraApi(), sesion.token());
                redirect.addFlashAttribute(AVISO, "Se guardaron los cambios de @" + cuenta.username() + ".");
                return "redirect:/admin/usuarios/" + id;
            } catch (RechazoBackendException e) {
                rechazos(e, resultado, CAMPOS_EDICION, model);
            }
        }
        model.addAttribute("cuenta", backend.usuario(id, sesion.token()));
        model.addAttribute("clave", new CambioClaveForm());
        return VISTA_EDITAR;
    }

    @PostMapping("/{id}/clave")
    public String cambiarClave(@PathVariable Long id, @Valid @ModelAttribute("clave") CambioClaveForm clave,
                               BindingResult resultado, @AuthenticationPrincipal SesionUsuario sesion, Model model,
                               RedirectAttributes redirect) {
        if (clave.getPassword() != null && !clave.coinciden()) {
            resultado.rejectValue("confirmacion", "distinta", "Las contraseñas no coinciden");
        }
        if (!resultado.hasErrors()) {
            try {
                backend.cambiarClave(id, clave.getPassword(), sesion.token());
                redirect.addFlashAttribute(AVISO, "Se asignó la contraseña nueva. Las sesiones abiertas de esa "
                        + "cuenta se cerrarán en su próxima acción.");
                return "redirect:/admin/usuarios/" + id;
            } catch (RechazoBackendException e) {
                if (e.getErrores().containsKey("password")) {
                    resultado.rejectValue("password", "api", e.getErrores().get("password"));
                }
                model.addAttribute("errorClave", e.getMessage());
            }
        }
        UsuarioAdmin cuenta = backend.usuario(id, sesion.token());
        model.addAttribute("cuenta", cuenta);
        model.addAttribute("form", UsuarioEdicionForm.de(cuenta));
        clave.setPassword(null);
        clave.setConfirmacion(null);
        return VISTA_EDITAR;
    }

    /** Activa o desactiva la cuenta desde el listado, sin cambiar sus otros datos. */
    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Long id, @AuthenticationPrincipal SesionUsuario sesion,
                                RedirectAttributes redirect) {
        UsuarioAdmin cuenta = backend.usuario(id, sesion.token());
        UsuarioEdicionForm form = UsuarioEdicionForm.de(cuenta);
        form.setActivo(!cuenta.activo());
        try {
            backend.actualizarUsuario(id, form.paraApi(), sesion.token());
            redirect.addFlashAttribute(AVISO, (cuenta.activo() ? "Se desactivó" : "Se activó")
                    + " la cuenta @" + cuenta.username() + ".");
        } catch (RechazoBackendException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    private static void rechazos(RechazoBackendException e, BindingResult resultado, Set<String> campos, Model model) {
        e.getErrores().forEach((campo, mensaje) -> {
            if (campos.contains(campo)) {
                resultado.rejectValue(campo, "api", mensaje);
            }
        });
        model.addAttribute(ERROR_GENERAL, e.getMessage());
    }
}
