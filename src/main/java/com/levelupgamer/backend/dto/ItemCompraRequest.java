
package com.levelupgamer.backend.dto;

import jakarta.validation.constraints.*;

public record ItemCompraRequest(

    @NotBlank
    String codigo,

    @NotNull
    @Min(1)
    @Max(999)
    Integer cantidad

) {}
