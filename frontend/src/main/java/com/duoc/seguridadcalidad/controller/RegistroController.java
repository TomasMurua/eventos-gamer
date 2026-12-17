package com.duoc.seguridadcalidad.controller;

import com.duoc.seguridadcalidad.backend.BackendClient;
import com.duoc.seguridadcalidad.backend.RechazoBackendException;
import com.duoc.seguridadcalidad.controller.form.CuentaForm;
import com.duoc.seguridadcalidad.controller.form.RegistroEmpresaForm;
import com.duoc.seguridadcalidad.controller.form.RegistroForm;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * Publica: creacion de cuentas de personas (rol USER) y de empresas (rol EMPRESA). El rol lo asigna la API segun la
 * ruta, y la contrasena queda solo como hash en la API.
 */
@Controller
public class RegistroController {

    private static final Set<String> CAMPOS = Set.of("nombre", "username", "email", "password");

    private final BackendClient backend;

    public RegistroController(BackendClient backend) {
        this.backend = backend;
    }

    @GetMapping("/registro")
    public String formulario(Principal principal, Model model) {
        if (principal != null) {
            return "redirect:/eventos";
        }
        model.addAttribute("form", new RegistroForm());
        return "registro";
    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("form") RegistroForm form, BindingResult resultado,
                            HttpServletRequest request, Model model) {
        return crear(form, resultado, request, model, backend::registrar, "registro");
    }

    @GetMapping("/registro/empresa")
    public String formularioEmpresa(Principal principal, Model model) {
        if (principal != null) {
            return "redirect:/eventos";
        }
        model.addAttribute("form", new RegistroEmpresaForm());
        return "registro-empresa";
    }

    @PostMapping("/registro/empresa")
    public String registrarEmpresa(@Valid @ModelAttribute("form") RegistroEmpresaForm form, BindingResult resultado,
                                   HttpServletRequest request, Model model) {
        return crear(form, resultado, request, model, backend::registrarEmpresa, "registro-empresa");
    }

    private String crear(CuentaForm form, BindingResult resultado, HttpServletRequest request, Model model,
                         BiConsumer<Map<String, String>, String> registrar, String vista) {
        if (form.clavesDistintas()) {
            resultado.rejectValue("confirmacion", "distinta", "Las contraseñas no coinciden");
        }
        if (!resultado.hasErrors()) {
            try {
                registrar.accept(form.paraApi(), request.getRemoteAddr());
                return "redirect:/login?registrado";
            } catch (RechazoBackendException e) {
                e.getErrores().forEach((campo, mensaje) -> {
                    if (CAMPOS.contains(campo)) {
                        resultado.rejectValue(campo, "api", mensaje);
                    }
                });
                model.addAttribute("errorGeneral", e.getMessage());
            }
        }
        form.olvidarClaves();
        return vista;
    }
}
