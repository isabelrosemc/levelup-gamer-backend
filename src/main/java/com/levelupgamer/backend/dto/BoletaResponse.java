
package com.levelupgamer.backend.dto;

import java.time.LocalDateTime;
import java.util.List;

public record BoletaResponse(

    Long id,
    LocalDateTime fecha,
    Long usuarioId,
    String tipoEntrega,
    Integer subtotal,
    Integer descuentoAplicado,
    Integer costoEnvio,
    Integer total,
    List<Detalle> detalles

) {

    public record Detalle(

        Long productoId,
        String codigo,
        String nombre,
        Integer cantidad,
        Integer precioUnitario,
        Integer subtotal

    ) {}
}
