package com.duoc.seguridadcalidad.controller;

import com.duoc.seguridadcalidad.backend.BackendClient;
import com.duoc.seguridadcalidad.backend.RechazoBackendException;
import com.duoc.seguridadcalidad.controller.form.PerfilForm;
import com.duoc.seguridadcalidad.security.SesionUsuario;
import jakarta.validation.Valid;
import java.util.Set;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Privada: perfil del usuario que inicio sesion, con sus avisos, y el formulario para editarlo. */
@Controller
public class PerfilController {

    private static final Set<String> CAMPOS = Set.of("nombre", "juegosInteres", "avatar");

    private final BackendClient backend;

    public PerfilController(BackendClient backend) {
        this.backend = backend;
    }

    @GetMapping("/perfil")
    public String perfil(@AuthenticationPrincipal SesionUsuario sesion, Model model) {
        model.addAttribute("usuario", backend.yo(sesion.token()));
        model.addAttribute("avisos", backend.avisos(sesion.token()));
        model.addAttribute("avatares", PerfilForm.AVATARES);
        return "perfil";
    }

    @GetMapping("/perfil/editar")
    public String formulario(@AuthenticationPrincipal SesionUsuario sesion, Model model) {
        model.addAttribute("form", PerfilForm.de(backend.yo(sesion.token())));
        model.addAttribute("avatares", PerfilForm.AVATARES);
        return "perfil-editar";
    }

    @PostMapping("/perfil/editar")
    public String guardar(@Valid @ModelAttribute("form") PerfilForm form, BindingResult resultado,
                          @AuthenticationPrincipal SesionUsuario sesion, Model model, RedirectAttributes redirect) {
        if (!form.avatarValido()) {
            resultado.rejectValue("avatar", "lista", "Elige uno de los avatares de la lista");
        }
        if (!resultado.hasErrors()) {
            try {
                backend.actualizarPerfil(form.paraApi(), sesion.token());
                redirect.addFlashAttribute("aviso", "Guardaste los cambios de tu perfil.");
                return "redirect:/perfil";
            } catch (RechazoBackendException e) {
                e.getErrores().forEach((campo, mensaje) -> {
                    if (CAMPOS.contains(campo)) {
                        resultado.rejectValue(campo, "api", mensaje);
                    }
                });
                model.addAttribute("errorGeneral", e.getMessage());
            }
        }
        model.addAttribute("avatares", PerfilForm.AVATARES);
        return "perfil-editar";
    }
}
