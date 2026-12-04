package com.levelupgamer.backend.service;

import com.levelupgamer.backend.dto.RegistroUsuarioRequest;
import com.levelupgamer.backend.dto.UsuarioRegistradoResponse;
import com.levelupgamer.backend.model.Usuario;
import com.levelupgamer.backend.repository.UsuarioRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Locale;
import com.levelupgamer.backend.dto.LoginRequest;
import com.levelupgamer.backend.dto.LoginResponse;

@Service
public class AuthService {

    
private final UsuarioRepository usuarioRepository;
private final JwtService jwtService;

private final BCryptPasswordEncoder encoder =
        new BCryptPasswordEncoder();

public AuthService(
        UsuarioRepository usuarioRepository,
        JwtService jwtService) {

    this.usuarioRepository = usuarioRepository;
    this.jwtService = jwtService;
}


    // ==========================================
    // REGISTRO DE USUARIOS
    // ==========================================

    @Transactional
    public UsuarioRegistradoResponse registrar(
            RegistroUsuarioRequest datos) {

        // Normalizar correo electrónico
        String correo = datos.correo()
                .trim()
                .toLowerCase(Locale.ROOT);

        // Normalizar RUN chileno
        String run = datos.run()
                .trim()
                .replace(".", "")
                .replace("-", "")
                .toUpperCase(Locale.ROOT);

        // ======================================
        // VALIDACIÓN DE MAYORÍA DE EDAD
        // ======================================

        if (datos.fechaNacimiento()
                .isAfter(LocalDate.now().minusYears(18))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debes tener al menos 18 años"
            );
        }

        // ======================================
        // VALIDACIÓN DEL RUN
        // ======================================

        if (!runValido(run)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El RUN ingresado no es válido"
            );
        }

        // ======================================
        // VALIDACIÓN DE CORREO DUPLICADO
        // ======================================

        if (usuarioRepository.existsByEmailIgnoreCase(correo)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El correo electrónico ya está registrado"
            );
        }

        // ======================================
        // VALIDACIÓN DE RUN DUPLICADO
        // ======================================

        if (usuarioRepository.existsByRun(run)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El RUN ya está registrado"
            );
        }

        // ======================================
        // CREAR USUARIO
        // ======================================

        Usuario usuario = new Usuario();

        usuario.setRun(run);

        usuario.setNombre(
                datos.nombre().trim()
        );

        usuario.setApellidos(
                datos.apellidos().trim()
        );

        usuario.setEmail(correo);

        // Proteger la contraseña con BCrypt
        // Nunca se guarda la contraseña original
        usuario.setPassword(
                encoder.encode(datos.contrasena())
        );

        // El registro público solo permite CLIENTE
        usuario.setRol("CLIENTE");

        usuario.setFechaNacimiento(
                datos.fechaNacimiento()
        );

        usuario.setRegion(
                datos.region().trim()
        );

        usuario.setComuna(
                datos.comuna().trim()
        );

        usuario.setDireccion(
                datos.direccion().trim()
        );

        // ======================================
        // DESCUENTO DUOC
        // ======================================

        boolean esDuoc =
                correo.endsWith("@duoc.cl") ||
                correo.endsWith("@profesor.duoc.cl");

        usuario.setDescuentoDuoc(esDuoc);

        // ======================================
        // GUARDAR EN MARIADB
        // ======================================

        Usuario guardado =
                usuarioRepository.save(usuario);

        // ======================================
        // RESPONDER SIN CONTRASEÑA
        // ======================================

        return new UsuarioRegistradoResponse(
                guardado.getId(),
                guardado.getRun(),
                guardado.getNombre(),
                guardado.getApellidos(),
                guardado.getEmail(),
                guardado.getRol(),
                guardado.isDescuentoDuoc()
        );
    }




// ==========================================
// INICIO DE SESIÓN
// ==========================================

@Transactional(readOnly = true)
public LoginResponse login(LoginRequest datos) {

    String correo = datos.correo()
            .trim()
            .toLowerCase(Locale.ROOT);

    // Buscar el usuario registrado
    Usuario usuario = usuarioRepository
            .findByEmailIgnoreCase(correo)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Credenciales incorrectas"
            ));

    // Comparar la contraseña con el hash BCrypt guardado
    if (!encoder.matches(
            datos.contrasena(),
            usuario.getPassword())) {

        throw new ResponseStatusException(
            HttpStatus.UNAUTHORIZED,
            "Credenciales incorrectas"
        );
    }

    // Generar JWT firmado
    String token = jwtService.generarToken(usuario);

    // Respuesta segura, sin contraseña
    UsuarioRegistradoResponse datosUsuario =
            new UsuarioRegistradoResponse(
                usuario.getId(),
                usuario.getRun(),
                usuario.getNombre(),
                usuario.getApellidos(),
                usuario.getEmail(),
                usuario.getRol(),
                usuario.isDescuentoDuoc()
            );

    return new LoginResponse(
            token,
            usuario.getRol(),
            datosUsuario
    );
}
    // ==========================================
    // VALIDACIÓN DE RUN CHILENO
    // ==========================================

    private boolean runValido(String run) {

        // RUN sin puntos ni guion
        // Debe tener entre 6 y 8 dígitos,
        // seguidos de un dígito verificador
        if (!run.matches("[0-9]{6,8}[0-9K]")) {
            return false;
        }

        // Separar cuerpo del dígito verificador
        String cuerpo =
                run.substring(0, run.length() - 1);

        char dvIngresado =
                run.charAt(run.length() - 1);

        int suma = 0;
        int multiplicador = 2;

        // Aplicar algoritmo módulo 11
        for (int i = cuerpo.length() - 1; i >= 0; i--) {

            int digito = cuerpo.charAt(i) - '0';

            suma += digito * multiplicador;

            multiplicador =
                    multiplicador == 7
                            ? 2
                            : multiplicador + 1;
        }

        int resultado = 11 - (suma % 11);

        char dvEsperado;

        if (resultado == 11) {

            dvEsperado = '0';

        } else if (resultado == 10) {

            dvEsperado = 'K';

        } else {

            dvEsperado =
                    (char) ('0' + resultado);
        }

        return dvIngresado == dvEsperado;
    }
}
