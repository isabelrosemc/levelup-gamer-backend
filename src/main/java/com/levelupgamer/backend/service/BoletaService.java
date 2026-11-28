
package com.levelupgamer.backend.service;

import com.levelupgamer.backend.dto.BoletaResponse;
import com.levelupgamer.backend.dto.CrearBoletaRequest;
import com.levelupgamer.backend.dto.ItemCompraRequest;

import com.levelupgamer.backend.model.Boleta;
import com.levelupgamer.backend.model.DetalleBoleta;
import com.levelupgamer.backend.model.Producto;
import com.levelupgamer.backend.model.Usuario;

import com.levelupgamer.backend.repository.BoletaRepository;
import com.levelupgamer.backend.repository.ProductoRepository;
import com.levelupgamer.backend.repository.UsuarioRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

@Service
public class BoletaService {

    private final BoletaRepository boletaRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    public BoletaService(
            BoletaRepository boletaRepository,
            ProductoRepository productoRepository,
            UsuarioRepository usuarioRepository) {

        this.boletaRepository = boletaRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // ==========================================
    // REGISTRAR COMPRA
    // ==========================================

    @Transactional
    public BoletaResponse crear(
            CrearBoletaRequest datos,
            String correoAutenticado) {

        // Identificar usuario mediante JWT
        Usuario usuario = usuarioRepository
                .findByEmailIgnoreCase(correoAutenticado)
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario no encontrado"
                ));

        // Determinar despacho desde reglas del backend
        String entrega = datos.tipoEntrega()
                .trim()
                .toLowerCase(Locale.ROOT);

        int costoEnvio = switch (entrega) {
            case "estandar" -> 3990;
            case "express" -> 6990;
            default -> throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Tipo de entrega no válido"
            );
        };

        // Agrupar códigos repetidos y ordenar los productos
        // para adquirir los bloqueos en un orden consistente.
        Map<String, Integer> cantidades = new TreeMap<>();

        for (ItemCompraRequest item : datos.detalles()) {

            String codigo = item.codigo()
                    .trim()
                    .toUpperCase(Locale.ROOT);

            if (codigo.isBlank() ||
                    item.cantidad() < 1 ||
                    item.cantidad() > 999) {

                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Producto o cantidad no válida"
                );
            }

            cantidades.merge(
                codigo,
                item.cantidad(),
                Integer::sum
            );
        }

        Boleta boleta = new Boleta();
        boleta.setUsuario(usuario);
        boleta.setTipoEntrega(entrega);
        boleta.setCostoEnvio(costoEnvio);

        long subtotal = 0;

        // ======================================
        // VERIFICAR PRODUCTOS Y STOCK
        // ======================================

        for (Map.Entry<String, Integer> item :
                cantidades.entrySet()) {

            String codigo = item.getKey();
            int cantidad = item.getValue();

            Producto producto = productoRepository
                    .buscarParaCompra(codigo)
                    .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Producto no encontrado: " + codigo
                    ));

            if (producto.getStock() < cantidad) {

                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Stock insuficiente: " + codigo
                );
            }

            // El precio se obtiene de MariaDB
            int precioBase = producto.getPrecio();

            // Aplicar descuento de oferta del producto
            int descuentoOferta =
                    producto.getDescuentoOferta() == null
                        ? 0
                        : producto.getDescuentoOferta();

            if (precioBase < 1 ||
                    descuentoOferta < 0 ||
                    descuentoOferta > 90) {

                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Precio u oferta no válidos: " + codigo
                );
            }

            long precioCalculado =
                    ((long) precioBase *
                    (100 - descuentoOferta) + 50) / 100;

            int precioUnitario = Math.toIntExact(
                    Math.max(1, precioCalculado)
            );

            subtotal +=
                    (long) precioUnitario * cantidad;

            // Descontar stock
            producto.setStock(
                    producto.getStock() - cantidad
            );

            // Crear detalle de compra
            DetalleBoleta detalle =
                    new DetalleBoleta();

            detalle.setProducto(producto);
            detalle.setCantidad(cantidad);
            detalle.setPrecioUnitario(precioUnitario);
            detalle.setBoleta(boleta);

            boleta.getDetalles().add(detalle);
        }

        // Evitar exceder la capacidad de Integer
        if (subtotal > Integer.MAX_VALUE - costoEnvio) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El total de la compra es demasiado alto"
            );
        }

        // ======================================
        // CALCULAR DESCUENTO DUOC
        // ======================================

        int descuentoDuoc = usuario.isDescuentoDuoc()
                ? Math.toIntExact(
                    (subtotal * 20 + 50) / 100
                )
                : 0;

        int total = Math.toIntExact(
                subtotal - descuentoDuoc + costoEnvio
        );

        boleta.setSubtotal(
                Math.toIntExact(subtotal)
        );

        boleta.setDescuentoAplicado(descuentoDuoc);
        boleta.setTotal(total);

        // Guarda boleta y detalles por cascada JPA
        Boleta guardada = boletaRepository.save(boleta);

        return convertirRespuesta(guardada);
    }

    // ==========================================
    // CONSULTAR TODAS LAS BOLETAS
    // ==========================================

    @Transactional(readOnly = true)
    public List<BoletaResponse> listarTodas() {

        return boletaRepository
                .findAllByOrderByFechaDesc()
                .stream()
                .map(this::convertirRespuesta)
                .toList();
    }

    // ==========================================
    // CONSULTAR MIS COMPRAS
    // ==========================================

    @Transactional(readOnly = true)
    public List<BoletaResponse> misCompras(String correo) {

        return boletaRepository
                .findByUsuario_EmailIgnoreCaseOrderByFechaDesc(
                    correo
                )
                .stream()
                .map(this::convertirRespuesta)
                .toList();
    }

    // ==========================================
    // CONSULTAR BOLETA POR ID
    // ==========================================

    @Transactional(readOnly = true)
    public BoletaResponse buscarPorId(
            Long id,
            Authentication autenticacion) {

        Boleta boleta = boletaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Boleta no encontrada"
                ));

        boolean personalAutorizado =
                autenticacion.getAuthorities()
                    .stream()
                    .anyMatch(permiso ->
                        permiso.getAuthority()
                            .equals("ROLE_ADMINISTRADOR") ||
                        permiso.getAuthority()
                            .equals("ROLE_VENDEDOR")
                    );

        boolean esPropietario =
                boleta.getUsuario()
                    .getEmail()
                    .equalsIgnoreCase(
                        autenticacion.getName()
                    );

        if (!personalAutorizado && !esPropietario) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "No puedes consultar esta boleta"
            );
        }

        return convertirRespuesta(boleta);
    }

    // ==========================================
    // CONVERTIR ENTIDAD A RESPUESTA
    // ==========================================

    private BoletaResponse convertirRespuesta(
            Boleta boleta) {

        List<BoletaResponse.Detalle> detalles =
                boleta.getDetalles()
                    .stream()
                    .map(detalle -> {

                        Producto producto =
                                detalle.getProducto();

                        return new BoletaResponse.Detalle(
                            producto.getId(),
                            producto.getCodigo(),
                            producto.getNombre(),
                            detalle.getCantidad(),
                            detalle.getPrecioUnitario(),
                            Math.toIntExact(
                                (long) detalle.getPrecioUnitario()
                                * detalle.getCantidad()
                            )
                        );
                    })
                    .toList();

        return new BoletaResponse(
                boleta.getId(),
                boleta.getFecha(),
                boleta.getUsuario().getId(),
                boleta.getTipoEntrega(),
                boleta.getSubtotal(),
                boleta.getDescuentoAplicado(),
                boleta.getCostoEnvio(),
                boleta.getTotal(),
                detalles
        );
    }
}
