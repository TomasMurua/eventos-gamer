package com.duoc.seguridadcalidad.api.controller;

import com.duoc.seguridadcalidad.api.dto.ColaModeracion;
import com.duoc.seguridadcalidad.api.service.ModeracionService;
import com.duoc.seguridadcalidad.api.service.ModeracionService.Vista;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Solo ADMIN (regla /api/admin/** en SecurityConfig): moderacion de comentarios. */
@RestController
@RequestMapping("/api/admin/comentarios")
public class ModeracionController {

    private final ModeracionService service;

    public ModeracionController(ModeracionService service) {
        this.service = service;
    }

    /** Cola de moderacion: PENDIENTES (por defecto), DENUNCIADOS o RECHAZADOS. */
    @GetMapping
    public ColaModeracion cola(@RequestParam(defaultValue = "PENDIENTES") Vista vista) {
        return service.cola(vista);
    }

    @PostMapping("/{id}/aprobar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void aprobar(@PathVariable Long id, Principal principal) {
        service.aprobar(id, principal.getName());
    }

    @PostMapping("/{id}/rechazar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rechazar(@PathVariable Long id, Principal principal) {
        service.rechazar(id, principal.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id, Principal principal) {
        service.eliminar(id, principal.getName());
    }
}
