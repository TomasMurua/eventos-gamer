package com.duoc.seguridadcalidad.controller;

import com.duoc.seguridadcalidad.backend.BackendClient;
import com.duoc.seguridadcalidad.backend.Dtos.Marca;
import com.duoc.seguridadcalidad.backend.Dtos.MarcaEvento;
import com.duoc.seguridadcalidad.backend.RechazoBackendException;
import com.duoc.seguridadcalidad.controller.form.MarcaForm;
import com.duoc.seguridadcalidad.security.SesionUsuario;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Solo rol EMPRESA (regla en WebSecurityConfig): administrar las marcas de la empresa. */
@Controller
@RequestMapping("/empresa/marcas")
public class EmpresaController {

    private static final Set<String> CAMPOS = Set.of("marca", "mensaje", "rubro", "eventos");
    private static final String VISTA_FORM = "empresa/marca-form";
    private static final String REDIRECT_LISTA = "redirect:/empresa/marcas";

    private final BackendClient backend;

    public EmpresaController(BackendClient backend) {
        this.backend = backend;
    }

    @GetMapping
    public String marcas(@AuthenticationPrincipal SesionUsuario sesion, Model model) {
        model.addAttribute("marcas", backend.marcas(sesion.token()));
        return "empresa/marcas";
    }

    @GetMapping("/nueva")
    public String nueva(Model model) {
        return formulario(new MarcaForm(), null, List.of(), model);
    }

    @PostMapping("/nueva")
    public String crear(@Valid @ModelAttribute("form") MarcaForm form, BindingResult resultado,
                        @AuthenticationPrincipal SesionUsuario sesion, Model model, RedirectAttributes redirect) {
        validar(form, resultado);
        if (!resultado.hasErrors()) {
            try {
                backend.crearMarca(form.paraApi(), sesion.token());
                redirect.addFlashAttribute("aviso", "Creaste la marca.");
                return REDIRECT_LISTA;
            } catch (RechazoBackendException e) {
                rechazo(e, resultado, model);
            }
        }
        return formulario(form, null, List.of(), model);
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, @AuthenticationPrincipal SesionUsuario sesion, Model model) {
        Marca marca = buscar(id, sesion);
        return formulario(MarcaForm.de(marca), id, marca.eventos(), model);
    }

    @PostMapping("/{id}/editar")
    public String actualizar(@PathVariable Long id, @Valid @ModelAttribute("form") MarcaForm form,
                             BindingResult resultado, @AuthenticationPrincipal SesionUsuario sesion, Model model,
                             RedirectAttributes redirect) {
        Marca actual = buscar(id, sesion);
        validar(form, resultado);
        if (!resultado.hasErrors()) {
            try {
                backend.actualizarMarca(id, form.paraApi(), sesion.token());
                redirect.addFlashAttribute("aviso", "Guardaste los cambios de la marca.");
                return REDIRECT_LISTA;
            } catch (RechazoBackendException e) {
                rechazo(e, resultado, model);
            }
        }
        return formulario(form, id, actual.eventos(), model);
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id, @AuthenticationPrincipal SesionUsuario sesion,
                           RedirectAttributes redirect) {
        backend.eliminarMarca(id, sesion.token());
        redirect.addFlashAttribute("aviso", "Eliminaste la marca.");
        return REDIRECT_LISTA;
    }

    private Marca buscar(Long id, SesionUsuario sesion) {
        return backend.marca(id, sesion.token()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private static void validar(MarcaForm form, BindingResult resultado) {
        if (form.sinUbicacion()) {
            resultado.reject("ubicacion", "Elige al menos una sección o un evento donde mostrar la marca");
        }
    }

    private static void rechazo(RechazoBackendException e, BindingResult resultado, Model model) {
        e.getErrores().forEach((campo, mensaje) -> {
            if (CAMPOS.contains(campo)) {
                resultado.rejectValue(campo, "api", mensaje);
            }
        });
        model.addAttribute("errorGeneral", e.getMessage());
    }

    /**
     * Arma el formulario con los proximos eventos para elegir. Si la marca ya tenia eventos que pasaron, se agregan
     * a la lista para que guardar no los quite sin querer.
     */
    private String formulario(MarcaForm form, Long id, List<MarcaEvento> elegidos, Model model) {
        List<MarcaEvento> opciones = new ArrayList<>(backend.buscar(Map.of("desde", LocalDate.now().toString()))
                .stream().map(e -> new MarcaEvento(e.id(), e.nombre(), e.fechaHora())).toList());
        for (MarcaEvento e : elegidos) {
            if (opciones.stream().noneMatch(o -> o.id().equals(e.id()))) {
                opciones.add(e);
            }
        }
        model.addAttribute("form", form);
        model.addAttribute("marcaId", id);
        model.addAttribute("opcionesEventos", opciones);
        return VISTA_FORM;
    }
}
