package com.levelupgamer.backend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {

        registry.addMapping("/api/**")

            // Orígenes autorizados para React
            .allowedOrigins(
                "http://localhost:5173",
                "http://localhost:3000"
            )

            // Métodos HTTP permitidos
            .allowedMethods(
                "GET",
                "POST",
                "PUT",
                "DELETE",
                "OPTIONS"
            )

            // Cabeceras permitidas
            .allowedHeaders(
                "Authorization",
                "Content-Type",
                "Accept"
            )

            // Tiempo de caché de la solicitud preflight
            .allowCredentials(true)
            .maxAge(3600);
    }
}
