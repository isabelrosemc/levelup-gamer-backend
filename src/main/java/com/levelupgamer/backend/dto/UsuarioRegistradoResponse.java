
package com.levelupgamer.backend.dto;

public record UsuarioRegistradoResponse(
    Long id,
    String run,
    String nombre,
    String apellidos,
    String correo,
    String rol,
    boolean descuentoDuoc
) {}
