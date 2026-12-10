package com.duoc.seguridadcalidad.controller;

import com.duoc.seguridadcalidad.backend.BackendClient;
import com.duoc.seguridadcalidad.security.SesionUsuario;
import java.util.Map;
import java.util.Set;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Solo ADMIN: revision de los comentarios que retuvo el filtro automatico o que denunciaron los usuarios.
 * Cada accion vuelve a la misma vista de la cola.
 */
@Controller
@RequestMapping("/admin/comentarios")
public class ModeracionController {

    static final String PENDIENTES = "PENDIENTES";
    private static final Set<String> VISTAS = Set.of(PENDIENTES, "DENUNCIADOS", "RECHAZADOS");
    private static final String AVISO = "aviso";
    static final String YA_NO_ESTA = "Ese comentario ya no está en la cola: otro administrador lo revisó o lo eliminó.";
    /** Nombre corto de cada motivo de denuncia para la cola. */
    static final Map<String, String> MOTIVOS = Map.of("OFENSIVO", "Ofensivo", "ILEGAL", "Ilegal", "SPAM", "Spam",
            "OTRO", "Otro");

    private final BackendClient backend;

    public ModeracionController(BackendClient backend) {
        this.backend = backend;
    }

    @GetMapping
    public String cola(@RequestParam(defaultValue = PENDIENTES) String vista,
                       @AuthenticationPrincipal SesionUsuario sesion, Model model) {
        String elegida = vistaValida(vista);
        model.addAttribute("cola", backend.moderacion(elegida, sesion.token()));
        model.addAttribute("vista", elegida);
        model.addAttribute("motivos", MOTIVOS);
        return "admin/comentarios";
    }

    @PostMapping("/{id}/aprobar")
    public String aprobar(@PathVariable Long id, @RequestParam(defaultValue = PENDIENTES) String vista,
                          @AuthenticationPrincipal SesionUsuario sesion, RedirectAttributes redirect) {
        return moderar(id, "aprobar", "Comentario aprobado: ya se muestra en el evento.", vista, sesion, redirect);
    }

    @PostMapping("/{id}/rechazar")
    public String rechazar(@PathVariable Long id, @RequestParam(defaultValue = PENDIENTES) String vista,
                           @AuthenticationPrincipal SesionUsuario sesion, RedirectAttributes redirect) {
        return moderar(id, "rechazar", "Comentario rechazado: ya no se muestra en el evento.", vista, sesion,
                redirect);
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id, @RequestParam(defaultValue = PENDIENTES) String vista,
                           @AuthenticationPrincipal SesionUsuario sesion, RedirectAttributes redirect) {
        return moderar(id, "eliminar", "Comentario eliminado.", vista, sesion, redirect);
    }

    /** Si otro administrador ya lo resolvio o lo elimino, se avisa en la cola en vez de mostrar un error. */
    private String moderar(Long id, String accion, String aviso, String vista, SesionUsuario sesion,
                           RedirectAttributes redirect) {
        try {
            if ("eliminar".equals(accion)) {
                backend.eliminarComentarioModerado(id, sesion.token());
            } else {
                backend.moderar(id, accion, sesion.token());
            }
            redirect.addFlashAttribute(AVISO, aviso);
        } catch (HttpClientErrorException.NotFound e) {
            redirect.addFlashAttribute("error", YA_NO_ESTA);
        }
        return volver(vista);
    }

    /** Cualquier valor fuera de la lista vuelve a la vista de pendientes (no se arma una URL con texto libre). */
    static String vistaValida(String vista) {
        return VISTAS.contains(vista) ? vista : PENDIENTES;
    }

    private static String volver(String vista) {
        return "redirect:/admin/comentarios?vista=" + vistaValida(vista);
    }
}
