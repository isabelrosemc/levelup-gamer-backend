package com.levelupgamer.backend.controller;

import com.levelupgamer.backend.dto.*;
import com.levelupgamer.backend.service.UsuarioAdminService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@SecurityRequirement(name = "bearerAuth")
public class UsuarioAdminController {

    private final UsuarioAdminService usuarioAdminService;

    public UsuarioAdminController(
            UsuarioAdminService usuarioAdminService) {

        this.usuarioAdminService = usuarioAdminService;
    }

    // ==========================================
    // GET - LISTAR USUARIOS
    // ==========================================

    @GetMapping
    public List<UsuarioAdminResponse> listar() {

        return usuarioAdminService.listar();
    }

    // ==========================================
    // GET - BUSCAR USUARIO
    // ==========================================

    @GetMapping("/{id}")
    public UsuarioAdminResponse buscar(
            @PathVariable Long id) {

        return usuarioAdminService.buscar(id);
    }

    // ==========================================
    // POST - CREAR USUARIO
    // ==========================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioAdminResponse crear(
            @Valid @RequestBody CrearUsuarioAdminRequest datos) {

        return usuarioAdminService.crear(datos);
    }

    // ==========================================
    // PUT - ACTUALIZAR USUARIO
    // ==========================================

    @PutMapping("/{id}")
    public UsuarioAdminResponse actualizar(
            @PathVariable Long id,
            @Valid @RequestBody ActualizarUsuarioAdminRequest datos,
            @AuthenticationPrincipal Jwt jwt) {

        Long idAdministrador =
                ((Number) jwt.getClaim("usuarioId"))
                        .longValue();

        return usuarioAdminService.actualizar(
                id,
                datos,
                idAdministrador
        );
    }

    // ==========================================
    // DELETE - ELIMINAR USUARIO
    // ==========================================

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt) {

        Long idAdministrador =
                ((Number) jwt.getClaim("usuarioId"))
                        .longValue();

        usuarioAdminService.eliminar(
                id,
                idAdministrador
        );
    }
}
