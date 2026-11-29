package com.levelupgamer.backend.service;

import com.levelupgamer.backend.dto.*;
import com.levelupgamer.backend.model.Usuario;

import com.levelupgamer.backend.repository.UsuarioRepository;
import com.levelupgamer.backend.repository.BoletaRepository;
import com.levelupgamer.backend.repository.RefreshTokenRepository;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
public class UsuarioAdminService {

    private final UsuarioRepository usuarioRepository;
    private final BoletaRepository boletaRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AuthService authService;

    public UsuarioAdminService(
            UsuarioRepository usuarioRepository,
            BoletaRepository boletaRepository,
            RefreshTokenRepository refreshTokenRepository,
            AuthService authService) {

        this.usuarioRepository = usuarioRepository;
        this.boletaRepository = boletaRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.authService = authService;
    }

    // ==========================================
    // LISTAR TODOS LOS USUARIOS
    // ==========================================

    @Transactional(readOnly = true)
    public List<UsuarioAdminResponse> listar() {

        return usuarioRepository
                .findAll(Sort.by("id"))
                .stream()
                .map(UsuarioAdminResponse::desde)
                .toList();
    }

    // ==========================================
    // BUSCAR USUARIO POR ID
    // ==========================================

    @Transactional(readOnly = true)
    public UsuarioAdminResponse buscar(Long id) {

        return UsuarioAdminResponse.desde(
                obtenerUsuario(id)
        );
    }

    // ==========================================
    // CREAR USUARIO DESDE ADMINISTRACIÓN
    // ==========================================

    @Transactional
    public UsuarioAdminResponse crear(
            CrearUsuarioAdminRequest datos) {

        // Reutilizar el registro seguro ya implementado.
        // AuthService valida RUN, edad, duplicados
        // y protege la contraseña con BCrypt.

        RegistroUsuarioRequest registro =
                new RegistroUsuarioRequest(
                    datos.run(),
                    datos.nombre(),
                    datos.apellidos(),
                    datos.correo(),
                    datos.contrasena(),
                    datos.fechaNacimiento(),
                    datos.region(),
                    datos.comuna(),
                    datos.direccion()
                );

        UsuarioRegistradoResponse registrado =
                authService.registrar(registro);

        Usuario usuario =
                obtenerUsuario(registrado.id());

        // Solo un ADMINISTRADOR autenticado puede
        // acceder al endpoint que llama este método.
        usuario.setRol(datos.rol());

        Usuario guardado =
                usuarioRepository.save(usuario);

        return UsuarioAdminResponse.desde(guardado);
    }

    // ==========================================
    // ACTUALIZAR USUARIO
    // ==========================================

    @Transactional
    public UsuarioAdminResponse actualizar(
            Long id,
            ActualizarUsuarioAdminRequest datos,
            Long idAdministradorAutenticado) {

        Usuario usuario = obtenerUsuario(id);

        String correo = datos.correo()
                .trim()
                .toLowerCase(Locale.ROOT);

        // Impedir que el administrador cambie
        // accidentalmente su propio rol.
        if (usuario.getId().equals(idAdministradorAutenticado)
                && !usuario.getRol().equals(datos.rol())) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "No puedes cambiar tu propio rol"
            );
        }

        // Comprobar que el correo no pertenezca
        // a otro usuario.
        if (!usuario.getEmail().equalsIgnoreCase(correo)
                && usuarioRepository.existsByEmailIgnoreCase(correo)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "El correo ya está registrado"
            );
        }

        // Validar mayoría de edad.
        validarEdad(datos.fechaNacimiento());

        usuario.setNombre(datos.nombre().trim());
        usuario.setApellidos(datos.apellidos().trim());
        usuario.setEmail(correo);
        usuario.setRol(datos.rol());

        usuario.setFechaNacimiento(
                datos.fechaNacimiento()
        );

        usuario.setRegion(datos.region().trim());
        usuario.setComuna(datos.comuna().trim());
        usuario.setDireccion(datos.direccion().trim());

        // Recalcular elegibilidad de descuento
        // cuando se cambia el correo.
        boolean esDuoc =
                correo.endsWith("@duoc.cl") ||
                correo.endsWith("@profesor.duoc.cl");

        usuario.setDescuentoDuoc(esDuoc);

        Usuario actualizado =
                usuarioRepository.save(usuario);

        return UsuarioAdminResponse.desde(actualizado);
    }

    // ==========================================
    // ELIMINAR USUARIO
    // ==========================================

    @Transactional
    public void eliminar(
            Long id,
            Long idAdministradorAutenticado) {

        Usuario usuario = obtenerUsuario(id);

        // Impedir que el administrador
        // elimine su propia cuenta.
        if (usuario.getId().equals(idAdministradorAutenticado)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "No puedes eliminar tu propia cuenta"
            );
        }

        // Proteger la integridad referencial:
        // no eliminar cuentas con compras.
        if (boletaRepository.existsByUsuario_Id(id)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "El usuario tiene compras registradas"
            );
        }

        // Eliminar refresh tokens asociados.
        refreshTokenRepository.eliminarPorUsuarioId(id);

        // Eliminar usuario.
        usuarioRepository.delete(usuario);
    }

    // ==========================================
    // MÉTODOS AUXILIARES
    // ==========================================

    private Usuario obtenerUsuario(Long id) {

        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Usuario no encontrado"
                ));
    }

    private void validarEdad(LocalDate fechaNacimiento) {

        if (fechaNacimiento == null ||
                fechaNacimiento.isAfter(
                    LocalDate.now().minusYears(18)
                )) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El usuario debe tener al menos 18 años"
            );
        }
    }
}
