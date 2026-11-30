
package com.levelupgamer.backend.config;

import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import jakarta.servlet.DispatcherType;
@Configuration
public class SecurityConfig {

    // ==========================================
    // CLAVE SECRETA PARA JWT
    // ==========================================

    @Bean
    public SecretKey jwtKey(
            @Value("${app.jwt.secret-base64}") String claveBase64) {

        byte[] clave = Base64.getDecoder()
                .decode(claveBase64);

        if (clave.length < 32) {
            throw new IllegalArgumentException(
                "JWT_SECRET debe tener al menos 32 bytes"
            );
        }

        return new SecretKeySpec(clave, "HmacSHA256");
    }

    // ==========================================
    // GENERADOR DE JWT
    // ==========================================

    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtKey) {

        return NimbusJwtEncoder
                .withSecretKey(jwtKey)
                .algorithm(MacAlgorithm.HS256)
                .build();
    }

    // ==========================================
    // VALIDADOR DE JWT
    // ==========================================

    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwtKey) {

        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withSecretKey(jwtKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        decoder.setJwtValidator(
                JwtValidators.createDefaultWithIssuer(
                    "levelup-gamer"
                )
        );

        return decoder;
    }

    // ==========================================
    // CONVERTIR ROLES DEL JWT
    // ==========================================

    @Bean
    public JwtAuthenticationConverter
            jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter roles =
                new JwtGrantedAuthoritiesConverter();

        roles.setAuthoritiesClaimName("rol");
        roles.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(roles);

        return converter;
    }

    // ==========================================
    // CONFIGURACIÓN DE SEGURIDAD
    // ==========================================

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtConverter
    ) throws Exception {

        http

            // ==================================
            // CONFIGURACIÓN GENERAL
            // ==================================

            // API REST: la protección principal
            // utiliza JWT en el encabezado
            .csrf(AbstractHttpConfigurer::disable)

            // Utilizar nuestra configuración CORS
            .cors(Customizer.withDefaults())

            // Desactivar login por formulario
            .formLogin(AbstractHttpConfigurer::disable)

            // Desactivar autenticación HTTP Basic
            .httpBasic(AbstractHttpConfigurer::disable)

            // No crear sesiones HTTP tradicionales
            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )

            // ==================================
            // PERMISOS DE LOS ENDPOINTS
            // ==================================

        .authorizeHttpRequests(auth -> auth

            // Permitir que Spring Boot procese los errores
            // sin convertirlos en respuestas 401
            .dispatcherTypeMatchers(
                DispatcherType.ERROR
            ).permitAll()

            // CORS PREFLIGHT
            .requestMatchers(
                HttpMethod.OPTIONS,
                "/**"
            ).permitAll()

                // ----------------------------------
                // SWAGGER
                // ----------------------------------

                .requestMatchers(
                    "/swagger-ui.html",
                    "/swagger-ui/**",
                    "/v3/api-docs",
                    "/v3/api-docs/**"
                ).permitAll()

                // ----------------------------------
                // AUTENTICACIÓN
                // ----------------------------------

                // Registro, login, renovación y logout
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/auth/register",
                    "/api/auth/login",
                    "/api/auth/refresh",
                    "/api/auth/logout"
                ).permitAll()

                // ----------------------------------
                // CATÁLOGO PÚBLICO
                // ----------------------------------

                // Todos pueden consultar productos
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/productos",
                    "/api/productos/**"
                ).permitAll()

                // Todos pueden consultar categorías
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/categorias",
                    "/api/categorias/**"
                ).permitAll()

                // ----------------------------------
                // ADMINISTRACIÓN DEL CATÁLOGO
                // ----------------------------------

                // Las demás operaciones del catálogo
                // requieren rol ADMINISTRADOR
                .requestMatchers(
                    "/api/productos",
                    "/api/productos/**",
                    "/api/categorias",
                    "/api/categorias/**"
                ).hasRole("ADMINISTRADOR")

                // ----------------------------------
                // BOLETAS Y COMPRAS
                // ----------------------------------

                // CLIENTE y ADMINISTRADOR
                // pueden registrar compras
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/boletas"
                ).hasAnyRole(
                    "CLIENTE",
                    "ADMINISTRADOR"
                )

                // Consultar compras propias
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/boletas/mias"
                ).hasAnyRole(
                    "CLIENTE",
                    "ADMINISTRADOR"
                )

                // Ver todas las boletas:
                // ADMINISTRADOR y VENDEDOR
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/boletas"
                ).hasAnyRole(
                    "ADMINISTRADOR",
                    "VENDEDOR"
                )

                // Consultar boleta por ID
                // El servicio verificará la propiedad
                // si el usuario es CLIENTE
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/boletas/*"
                ).hasAnyRole(
                    "CLIENTE",
                    "ADMINISTRADOR",
                    "VENDEDOR"
                )

                // ----------------------------------
                // ADMINISTRACIÓN DE USUARIOS
                // ----------------------------------

                // Solo ADMINISTRADOR podrá gestionar
                // usuarios cuando implementemos su CRUD
                .requestMatchers(
                    "/api/usuarios",
                    "/api/usuarios/**"
                ).hasRole("ADMINISTRADOR")

                // ----------------------------------
                // OTRAS SOLICITUDES
                // ----------------------------------

                .anyRequest().authenticated()
            )

            // ==================================
            // VALIDACIÓN AUTOMÁTICA DE JWT
            // ==================================

            .oauth2ResourceServer(oauth2 ->
                oauth2.jwt(jwt ->
                    jwt.jwtAuthenticationConverter(
                        jwtConverter
                    )
                )
            );

        return http.build();
    }
}
