
package com.levelupgamer.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record CrearBoletaRequest(

    @NotBlank
    String tipoEntrega,

    @NotEmpty
    @Size(max = 50)
    List<@NotNull @Valid ItemCompraRequest> detalles

) {}
