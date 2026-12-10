package com.duoc.seguridadcalidad.api.controller;

import com.duoc.seguridadcalidad.api.dto.ActualizarUsuarioRequest;
import com.duoc.seguridadcalidad.api.dto.CambioClaveRequest;
import com.duoc.seguridadcalidad.api.dto.NuevoUsuarioRequest;
import com.duoc.seguridadcalidad.api.dto.UsuarioAdminDto;
import com.duoc.seguridadcalidad.api.service.AdminUsuariosService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Solo ADMIN (regla /api/admin/** en SecurityConfig): gestion de usuarios y administradores. */
@RestController
@RequestMapping("/api/admin/usuarios")
@Validated
public class AdminUsuarioController {

    private final AdminUsuariosService service;

    public AdminUsuarioController(AdminUsuariosService service) {
        this.service = service;
    }

    @GetMapping
    public List<UsuarioAdminDto> listar(@RequestParam(required = false) @Size(max = 60) String q) {
        return service.listar(q);
    }

    @GetMapping("/{id}")
    public UsuarioAdminDto obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioAdminDto crear(@Valid @RequestBody NuevoUsuarioRequest request, Principal principal) {
        return service.crear(request, principal.getName());
    }

    @PutMapping("/{id}")
    public UsuarioAdminDto actualizar(@PathVariable Long id, @Valid @RequestBody ActualizarUsuarioRequest request,
                                      Principal principal) {
        return service.actualizar(id, request, principal.getName());
    }

    @PutMapping("/{id}/clave")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cambiarClave(@PathVariable Long id, @Valid @RequestBody CambioClaveRequest request,
                             Principal principal) {
        service.cambiarClave(id, request.password(), principal.getName());
    }
}
