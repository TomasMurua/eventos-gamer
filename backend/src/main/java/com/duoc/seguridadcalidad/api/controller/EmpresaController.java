package com.duoc.seguridadcalidad.api.controller;

import com.duoc.seguridadcalidad.api.dto.MarcaDto;
import com.duoc.seguridadcalidad.api.dto.MarcaRequest;
import com.duoc.seguridadcalidad.api.service.EmpresaService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Solo rol EMPRESA (regla en SecurityConfig): las marcas de la empresa dueña del token. */
@RestController
@RequestMapping("/api/empresa/marcas")
public class EmpresaController {

    private final EmpresaService empresas;

    public EmpresaController(EmpresaService empresas) {
        this.empresas = empresas;
    }

    @GetMapping
    public List<MarcaDto> marcas(Principal principal) {
        return empresas.marcas(principal.getName());
    }

    @GetMapping("/{id}")
    public MarcaDto marca(@PathVariable Long id, Principal principal) {
        return empresas.marca(principal.getName(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MarcaDto crear(@Valid @RequestBody MarcaRequest request, Principal principal) {
        return empresas.crear(principal.getName(), request);
    }

    @PutMapping("/{id}")
    public MarcaDto actualizar(@PathVariable Long id, @Valid @RequestBody MarcaRequest request, Principal principal) {
        return empresas.actualizar(principal.getName(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id, Principal principal) {
        empresas.eliminar(principal.getName(), id);
    }
}
