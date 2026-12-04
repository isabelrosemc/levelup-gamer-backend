package com.levelupgamer.backend.dto;

import com.levelupgamer.backend.model.Usuario;
import java.time.LocalDate;

public record UsuarioAdminResponse(

    Long id,
    String run,
    String nombre,
    String apellidos,
    String correo,
    String rol,
    LocalDate fechaNacimiento,
    String region,
    String comuna,
    String direccion,
    boolean descuentoDuoc

) {

    public static UsuarioAdminResponse desde(Usuario usuario) {

        return new UsuarioAdminResponse(
            usuario.getId(),
            usuario.getRun(),
            usuario.getNombre(),
            usuario.getApellidos(),
            usuario.getEmail(),
            usuario.getRol(),
            usuario.getFechaNacimiento(),
            usuario.getRegion(),
            usuario.getComuna(),
            usuario.getDireccion(),
            usuario.isDescuentoDuoc()
        );
    }
}
