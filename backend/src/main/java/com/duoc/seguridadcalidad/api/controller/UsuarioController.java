package com.duoc.seguridadcalidad.api.controller;

import com.duoc.seguridadcalidad.api.dto.AvisoDto;
import com.duoc.seguridadcalidad.api.dto.PerfilRequest;
import com.duoc.seguridadcalidad.api.dto.UsuarioDto;
import com.duoc.seguridadcalidad.api.service.PerfilService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Perfil del usuario dueno del token. Nadie puede leer ni cambiar el perfil de otra persona por esta ruta. */
@RestController
@RequestMapping("/api/usuarios/me")
public class UsuarioController {

    private final PerfilService perfiles;

    public UsuarioController(PerfilService perfiles) {
        this.perfiles = perfiles;
    }

    /** Privada: datos del perfil. */
    @GetMapping
    public UsuarioDto yo(Principal principal) {
        return perfiles.perfil(principal.getName());
    }

    /** Privada: cambia nombre, juegos de interes, avatar y opciones de aviso. */
    @PutMapping
    public UsuarioDto actualizar(@Valid @RequestBody PerfilRequest request, Principal principal) {
        return perfiles.actualizar(principal.getName(), request);
    }

    /** Privada: avisos segun las opciones del perfil. */
    @GetMapping("/avisos")
    public List<AvisoDto> avisos(Principal principal) {
        return perfiles.avisos(principal.getName());
    }
}
