
package com.levelupgamer.backend.controller;

import com.levelupgamer.backend.dto.BoletaResponse;
import com.levelupgamer.backend.dto.CrearBoletaRequest;
import com.levelupgamer.backend.service.BoletaService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/boletas")
@SecurityRequirement(name = "bearerAuth")
public class BoletaController {

    private final BoletaService boletaService;

    public BoletaController(BoletaService boletaService) {
        this.boletaService = boletaService;
    }

    // Registrar compra
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BoletaResponse crear(
            @Valid @RequestBody CrearBoletaRequest datos,
            Authentication autenticacion) {

        return boletaService.crear(
                datos,
                autenticacion.getName()
        );
    }

    // Ver todas las boletas: ADMINISTRADOR y VENDEDOR
    @GetMapping
    public List<BoletaResponse> listar() {

        return boletaService.listarTodas();
    }

    // Ver compras del usuario autenticado
    @GetMapping("/mias")
    public List<BoletaResponse> misCompras(
            Authentication autenticacion) {

        return boletaService.misCompras(
                autenticacion.getName()
        );
    }

    // Ver una boleta: dueño, ADMINISTRADOR o VENDEDOR
    @GetMapping("/{id}")
    public BoletaResponse buscarPorId(
            @PathVariable Long id,
            Authentication autenticacion) {

        return boletaService.buscarPorId(
                id,
                autenticacion
        );
    }
}
