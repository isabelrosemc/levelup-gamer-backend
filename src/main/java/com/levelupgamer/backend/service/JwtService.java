package com.levelupgamer.backend.service;

import com.levelupgamer.backend.model.Usuario;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final long duracionMinutos;

    public JwtService(
            JwtEncoder jwtEncoder,
            @Value("${app.jwt.access-minutes:15}")
            long duracionMinutos) {

        this.jwtEncoder = jwtEncoder;
        this.duracionMinutos = duracionMinutos;
    }

    public String generarToken(Usuario usuario) {

        Instant ahora = Instant.now();

        JwtClaimsSet datos = JwtClaimsSet.builder()
                .issuer("levelup-gamer")
                .subject(usuario.getEmail())
                .issuedAt(ahora)
                .expiresAt(
                    ahora.plus(duracionMinutos, ChronoUnit.MINUTES)
                )
                .claim("rol", usuario.getRol())
                .claim("usuarioId", usuario.getId())
                .build();

        JwsHeader encabezado = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(encabezado, datos)
        ).getTokenValue();
    }
}
