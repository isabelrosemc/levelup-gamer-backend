package com.levelupgamer.backend.dto;

public record LoginResponse(

    String token,
    String rol,
    UsuarioRegistradoResponse usuario

) {}
