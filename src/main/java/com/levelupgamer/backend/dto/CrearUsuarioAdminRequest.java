package com.levelupgamer.backend.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record CrearUsuarioAdminRequest(

    @NotBlank
    String run,

    @NotBlank
    String nombre,

    @NotBlank
    String apellidos,

    @NotBlank
    @Email
    String correo,

    @NotBlank
    @Size(min = 8, max = 72)
    String contrasena,

    @NotNull
    @Past
    LocalDate fechaNacimiento,

    @NotBlank
    String region,

    @NotBlank
    String comuna,

    @NotBlank
    String direccion,

    @NotBlank
    @Pattern(regexp = "CLIENTE|VENDEDOR|ADMINISTRADOR")
    String rol

) {}
