
package com.levelupgamer.backend.service;

import com.levelupgamer.backend.dto.LoginResponse;
import com.levelupgamer.backend.dto.UsuarioRegistradoResponse;
import com.levelupgamer.backend.model.RefreshToken;
import com.levelupgamer.backend.model.Usuario;
import com.levelupgamer.backend.repository.RefreshTokenRepository;
import com.levelupgamer.backend.repository.UsuarioRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class RefreshTokenService {

    private static final Duration DURACION = Duration.ofDays(7);

    private static final SecureRandom RANDOM =
            new SecureRandom();

    private final RefreshTokenRepository tokenRepository;
    private final UsuarioRepository usuarioRepository;
    private final JwtService jwtService;

    public RefreshTokenService(
            RefreshTokenRepository tokenRepository,
            UsuarioRepository usuarioRepository,
            JwtService jwtService) {

        this.tokenRepository = tokenRepository;
        this.usuarioRepository = usuarioRepository;
        this.jwtService = jwtService;
    }

    public record Renovacion(
            LoginResponse respuesta,
            String nuevoRefreshToken
    ) {}

    // Generar refresh token después del login
    @Transactional
    public String crearParaUsuario(Long usuarioId) {

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario no encontrado"
                ));

        return guardarNuevoToken(usuario);
    }

    // Renovar los tokens de una sesión
    @Transactional
    public Renovacion renovar(String tokenOriginal) {

        if (tokenOriginal == null || tokenOriginal.isBlank()) {
            throw tokenInvalido();
        }

        RefreshToken anterior = tokenRepository
                .findByTokenHash(calcularHash(tokenOriginal))
                .orElseThrow(this::tokenInvalido);

        Instant ahora = Instant.now();

        // No permitir tokens vencidos o revocados
        if (anterior.getFechaRevocacion() != null ||
            !anterior.getFechaExpiracion().isAfter(ahora)) {

            throw tokenInvalido();
        }

        // Invalidar el refresh token anterior
        anterior.setFechaRevocacion(ahora);
        tokenRepository.save(anterior);

        Usuario usuario = anterior.getUsuario();

        // Generar nuevo refresh token
        String nuevoRefreshToken = guardarNuevoToken(usuario);

        // Generar nuevo access token JWT
        String nuevoAccessToken = jwtService.generarToken(usuario);

        UsuarioRegistradoResponse datosUsuario =
                new UsuarioRegistradoResponse(
                    usuario.getId(),
                    usuario.getRun(),
                    usuario.getNombre(),
                    usuario.getApellidos(),
                    usuario.getEmail(),
                    usuario.getRol(),
                    usuario.isDescuentoDuoc()
                );

        LoginResponse respuesta = new LoginResponse(
                nuevoAccessToken,
                usuario.getRol(),
                datosUsuario
        );

        return new Renovacion(
                respuesta,
                nuevoRefreshToken
        );
    }

    // Revocar refresh token durante logout
    @Transactional
    public void revocar(String tokenOriginal) {

        if (tokenOriginal == null || tokenOriginal.isBlank()) {
            return;
        }

        tokenRepository
                .findByTokenHash(calcularHash(tokenOriginal))
                .ifPresent(token -> {

                    if (token.getFechaRevocacion() == null) {
                        token.setFechaRevocacion(Instant.now());
                        tokenRepository.save(token);
                    }
                });
    }

    // Crear token aleatorio y guardar solamente su hash
    private String guardarNuevoToken(Usuario usuario) {

        byte[] bytes = new byte[48];
        RANDOM.nextBytes(bytes);

        String tokenOriginal = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);

        RefreshToken registro = new RefreshToken();

        registro.setUsuario(usuario);
        registro.setTokenHash(calcularHash(tokenOriginal));
        registro.setFechaExpiracion(
                Instant.now().plus(DURACION)
        );

        tokenRepository.save(registro);

        return tokenOriginal;
    }

    // Crear huella SHA-256 del refresh token
    private String calcularHash(String token) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] resultado = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(resultado);

        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException(
                    "No está disponible SHA-256",
                    error
            );
        }
    }

    private ResponseStatusException tokenInvalido() {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Refresh token inválido o vencido"
        );
    }
}
