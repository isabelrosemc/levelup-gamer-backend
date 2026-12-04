# Level-Up Gamer — Backend

Backend de **Level-Up Gamer**, una tienda online de productos gamer. La aplicación expone una API REST utilizada por el frontend desarrollado con React y Vite.

> **Estado de esta documentación:** elaborada a partir de los archivos `AuthService.java` y `AuthController.java` compartidos. Las rutas de productos, categorías y otras operaciones deben agregarse tras revisar sus controladores.

## Tecnologías

- Java y Spring Boot
- Spring Web / API REST
- Spring Security y tokens JWT
- Spring Data JPA y MariaDB
- BCrypt para almacenar contraseñas mediante hash
- Swagger / OpenAPI para documentar y probar la API

## Funcionalidades de autenticación verificadas

- Registro de usuarios con validación de mayoría de edad, RUN chileno, correo y RUN duplicados.
- Normalización de correo y RUN antes de almacenar datos.
- Contraseñas protegidas mediante BCrypt.
- Asignación del rol `CLIENTE` al registrarse públicamente.
- Identificación de usuarios con correo `@duoc.cl` o `@profesor.duoc.cl` para el descuento Duoc.
- Inicio de sesión con JWT firmado, rol y datos del usuario en la respuesta.
- Generación y renovación de refresh tokens.
- Cierre de sesión con revocación del refresh token.

## Endpoints de autenticación

Prefijo de rutas: `/api/auth`.

| Método | Ruta | Descripción | Respuesta esperada |
| --- | --- | --- | --- |
| `POST` | `/api/auth/register` | Registrar un usuario | `201 Created` |
| `POST` | `/api/auth/login` | Validar credenciales, entregar JWT y establecer cookie de refresh | `200 OK` |
| `POST` | `/api/auth/refresh` | Renovar JWT y reemplazar refresh token | `200 OK` |
| `POST` | `/api/auth/logout` | Revocar refresh token y eliminar cookie | `204 No Content` |

El registro recibe los datos definidos en `RegistroUsuarioRequest`. Login recibe `LoginRequest` con `correo` y `contrasena`. Las respuestas de login y refresh utilizan `LoginResponse`.

## Funcionamiento de la sesión

1. El frontend envía correo y contraseña a `/api/auth/login`.
2. `AuthService` consulta a `UsuarioRepository` y valida la contraseña con BCrypt.
3. `JwtService` genera el JWT; `LoginResponse` lo devuelve en el JSON.
4. `RefreshTokenService` crea un refresh token, que `AuthController` envía mediante la cabecera `Set-Cookie`.
5. Para solicitudes protegidas, el frontend puede enviar el JWT mediante `Authorization: Bearer <token>`.
6. Cuando es necesario renovar, el frontend llama a `/api/auth/refresh`; el backend comprueba y rota el refresh token.
7. Al cerrar sesión, `/api/auth/logout` revoca el refresh token y solicita eliminar la cookie.

### Configuración de la cookie `refreshToken`

| Atributo | Valor configurado |
| --- | --- |
| Nombre | `refreshToken` |
| `HttpOnly` | `true` |
| `SameSite` | `Lax` |
| `Path` | `/api/auth` |
| `Max-Age` | 7 días |
| `Secure` | Según `app.cookie.secure`, predeterminado `false` |

La duración de **7 días corresponde a la cookie**, no necesariamente a la expiración del JWT ni a la vigencia del refresh token en la base de datos. Para producción sobre HTTPS, se debe configurar `app.cookie.secure=true`.

## Organización del backend

Los archivos compartidos permiten identificar estas responsabilidades:

```text
src/main/java/com/levelupgamer/backend/
├── controller/     # Endpoints HTTP, por ejemplo AuthController
├── service/        # Lógica de negocio y autenticación
├── dto/            # Datos de entrada y salida de la API
├── model/          # Entidades, por ejemplo Usuario
└── repository/     # Acceso a datos, por ejemplo UsuarioRepository
```

Las carpetas adicionales de configuración y seguridad dependen de la estructura real del repositorio.

## Requisitos para ejecutar

- JDK compatible con la versión de Spring Boot del proyecto (**verificar versión en `pom.xml` o `build.gradle`**).
- MariaDB en ejecución, con la base de datos y credenciales configuradas.
- Variables o propiedades de entorno requeridas por la aplicación, incluida `JWT_SECRET` si `JwtService` la utiliza.
- Maven o Gradle, según el archivo de construcción del repositorio.

### Configuración local

1. Revisa `src/main/resources/application.properties` o `application.yml` y configura la conexión a MariaDB según tu instalación.
2. Define `JWT_SECRET` antes de iniciar el backend, si ese es el nombre que utiliza tu configuración.
3. Inicia el proyecto desde su carpeta raíz.

Ejemplo para generar una clave aleatoria en **PowerShell** (la variable dura solamente durante la sesión actual y sus procesos hijos):

```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$rng.Dispose()
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
```

> **Seguridad:** no subas contraseñas, tokens reales, claves JWT ni archivos `.env` con secretos al repositorio. Mantén una clave estable entre reinicios si necesitas que los JWT emitidos sigan siendo válidos.

Si el proyecto usa el wrapper de Maven (`mvnw.cmd`):

```powershell
.\mvnw.cmd spring-boot:run
```

Si utiliza Maven instalado:

```powershell
mvn spring-boot:run
```

Verifica el puerto y la ruta base de tu configuración. El frontend compartido apunta por defecto a `http://localhost:8080/api`.

## Documentación y pruebas de API

El proyecto utiliza Swagger/OpenAPI. Si conserva la ruta estándar de Springdoc, prueba:

`http://localhost:8080/swagger-ui/index.html`

Verifica la URL real en la configuración de Swagger. Para probar endpoints protegidos, utiliza la autenticación JWT configurada en OpenAPI.

## Integración con frontend

El frontend utiliza Axios y una URL base configurable con `VITE_API_URL` (valor predeterminado `http://localhost:8080/api`). Sus interceptores agregan el access token a solicitudes protegidas y pueden llamar a `/auth/refresh` ante un error `401`. La opción `withCredentials: true` permite que el navegador gestione la cookie de refresh según las reglas CORS y sus atributos.

## Pendiente de completar antes de la entrega

- [ ] Integrantes del equipo.
- [ ] Versión exacta de Java y del framework.
- [ ] Nombre de la base de datos y pasos de creación, sin publicar credenciales.
- [ ] Endpoints adicionales de productos, categorías y administración verificados en sus controladores.
- [ ] Comandos y resultados de pruebas, si el repositorio incluye tests.
- [ ] URL definitiva de Swagger y del repositorio del frontend.

## Integrantes

Completar con los nombres de los integrantes del proyecto.
