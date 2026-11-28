
package com.levelupgamer.backend.controller;

import com.levelupgamer.backend.dto.RegistroUsuarioRequest;
import com.levelupgamer.backend.dto.UsuarioRegistradoResponse;
import com.levelupgamer.backend.dto.LoginRequest;
import com.levelupgamer.backend.dto.LoginResponse;

import com.levelupgamer.backend.service.AuthService;
import com.levelupgamer.backend.service.RefreshTokenService;

import io.swagger.v3.oas.annotations.Parameter;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    // ==========================================
    // SERVICIOS
    // ==========================================

    private final AuthService authService;
    private final RefreshTokenService refreshTokenService;

    @Value("${app.cookie.secure:false}")
    private boolean cookieSecure;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public AuthController(
            AuthService authService,
            RefreshTokenService refreshTokenService) {

        this.authService = authService;
        this.refreshTokenService = refreshTokenService;
    }

    // ==========================================
    // REGISTRAR USUARIO
    // ==========================================

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioRegistradoResponse registrar(
            @Valid @RequestBody RegistroUsuarioRequest datos) {

        return authService.registrar(datos);
    }

    // ==========================================
    // INICIAR SESIÓN
    // ==========================================

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest datos) {

        // Validar correo y contraseña
        LoginResponse respuesta =
                authService.login(datos);

        // Crear refresh token para el usuario
        String refreshToken = refreshTokenService
                .crearParaUsuario(
                    respuesta.usuario().id()
                );

        // Devolver JWT en JSON y refresh en cookie
        return ResponseEntity.ok()
                .header(
                    HttpHeaders.SET_COOKIE,
                    crearCookie(refreshToken).toString()
                )
                .body(respuesta);
    }

    // ==========================================
    // RENOVAR TOKEN JWT
    // ==========================================

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(

            // Ocultar parámetro en Swagger
            @Parameter(hidden = true)

            // Leer cookie automáticamente
            @CookieValue(
                name = "refreshToken",
                required = false
            ) String tokenOriginal) {

        // Validar el refresh token anterior,
        // revocarlo y generar nuevos tokens
        RefreshTokenService.Renovacion renovacion =
                refreshTokenService.renovar(tokenOriginal);

        // Enviar nuevo JWT y actualizar cookie
        return ResponseEntity.ok()
                .header(
                    HttpHeaders.SET_COOKIE,
                    crearCookie(
                        renovacion.nuevoRefreshToken()
                    ).toString()
                )
                .body(renovacion.respuesta());
    }

    // ==========================================
    // CERRAR SESIÓN
    // ==========================================

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(

            // Ocultar parámetro en Swagger
            @Parameter(hidden = true)

            // Leer cookie automáticamente
            @CookieValue(
                name = "refreshToken",
                required = false
            ) String tokenOriginal) {

        // Revocar el refresh token en MariaDB
        refreshTokenService.revocar(tokenOriginal);

        // Eliminar cookie del navegador
        ResponseCookie cookieVacia = ResponseCookie
                .from("refreshToken", "")
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path("/api/auth")
                .maxAge(Duration.ZERO)
                .build();

        // Responder 204 No Content
        return ResponseEntity.noContent()
                .header(
                    HttpHeaders.SET_COOKIE,
                    cookieVacia.toString()
                )
                .build();
    }

    // ==========================================
    // CREAR COOKIE DEL REFRESH TOKEN
    // ==========================================

    private ResponseCookie crearCookie(String valor) {

        return ResponseCookie
                .from("refreshToken", valor)

                // JavaScript no puede leer la cookie
                .httpOnly(true)

                // true en HTTPS de producción
                .secure(cookieSecure)

                // Restringir envío entre sitios
                .sameSite("Lax")

                // Solo enviar a rutas de autenticación
                .path("/api/auth")

                // Duración: siete días
                .maxAge(Duration.ofDays(7))

                .build();
    }
}
