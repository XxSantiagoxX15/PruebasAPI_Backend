package com.nomina.api.controller;

import com.nomina.api.exception.GlobalExceptionHandler.ErrorResponse;
import com.nomina.api.model.dto.AuthDtos.*;
import com.nomina.api.model.entity.User;
import com.nomina.api.security.NominaAuthentication;
import com.nomina.api.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticación", description = """
        Endpoints para todos los tipos de autenticación del sistema.

        **Métodos soportados:**
        - **BASIC** — Header Authorization: Basic base64(user:pass)
        - **API_KEY** — Header X-API-Key: <key>
        - **JWT** — POST /login → Header Authorization: Bearer <token>
        - **SESSION** — POST /session/login → Header X-Session-Id o cookie NOMINA_SESSION
        - **OAUTH2** — POST /oauth2/token → Header Authorization: Bearer <token>

        **Usuarios de prueba:** admin/admin123 (ADMIN), contador/contador123 (CONTADOR)

        **Permisos por rol:**
        | Rol | Métodos Auth |
        |-----|-------------|
        | ADMIN | BASIC, API_KEY, JWT, OAUTH2, SESSION |
        | CONTADOR | BASIC, API_KEY, JWT |
        | USUARIO | JWT, SESSION |
        | AUDITOR | API_KEY |
        """)
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Registrar usuario",
            description = "Crea un nuevo usuario en el sistema. Retorna API key generada e instrucciones de autenticación según el rol asignado. Si no se especifica rol, se asigna USUARIO por defecto.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Usuario registrado exitosamente",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = RegisterResponse.class))),
            @ApiResponse(responseCode = "400", description = "Error de validación en los campos de entrada o username/email ya existe",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class),
                            examples = {
                                    @ExampleObject(name = "Validación", value = """
                                            {"status": 400, "error": "Validation Error", "message": "Errores de validación en la solicitud", "validationErrors": {"username": "El username debe tener entre 3 y 50 caracteres", "email": "El email debe ser válido"}}
                                            """),
                                    @ExampleObject(name = "Duplicado", value = """
                                            {"status": 400, "error": "Bad Request", "message": "El username 'jperez' ya está registrado"}
                                            """)
                            })),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<RegisterResponse> register(
            @Parameter(description = "Datos del nuevo usuario", required = true)
            @Valid @RequestBody RegisterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(req));
    }

    @PostMapping("/login")
    @Operation(summary = "Login JWT",
            description = "Autenticación por credenciales → retorna access y refresh JWT tokens. Solo para roles con JWT habilitado (ADMIN, CONTADOR, USUARIO). El access token expira en 24 horas y el refresh token en 7 días.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Login exitoso — tokens JWT generados",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = TokenResponse.class))),
            @ApiResponse(responseCode = "400", description = "Error de validación en los campos de entrada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas (usuario no existe o contraseña incorrecta)",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {"status": 401, "error": "Unauthorized", "message": "Credenciales inválidas"}
                                    """))),
            @ApiResponse(responseCode = "403", description = "El rol del usuario no tiene permitido autenticarse por JWT",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {"status": 403, "error": "Forbidden", "message": "El tipo de autenticación JWT no está permitido para el rol AUDITOR"}
                                    """))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<TokenResponse> login(
            @Parameter(description = "Credenciales del usuario", required = true)
            @Valid @RequestBody LoginRequest req, HttpServletRequest request) {
        return ResponseEntity.ok(authService.login(req, request.getRemoteAddr()));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh JWT Token",
            description = "Genera nuevos access y refresh tokens usando el refresh token actual. El refresh token anterior se invalida (rotación de tokens).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tokens renovados exitosamente",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = TokenResponse.class))),
            @ApiResponse(responseCode = "400", description = "Error de validación — refresh token vacío",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Refresh token inválido, expirado o ya utilizado",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {"status": 401, "error": "Unauthorized", "message": "Refresh token inválido o expirado"}
                                    """))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<TokenResponse> refresh(
            @Parameter(description = "Refresh token obtenido en el login", required = true)
            @Valid @RequestBody RefreshRequest req) {
        return ResponseEntity.ok(authService.refresh(req.getRefreshToken()));
    }

    @PostMapping("/session/login")
    @Operation(summary = "Login por Sesión",
            description = "Autenticación por credenciales → retorna session ID para usar en header X-Session-Id o cookie NOMINA_SESSION. La sesión dura 24 horas. Solo para roles con SESSION habilitado (ADMIN, USUARIO).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sesión creada exitosamente — se establece cookie NOMINA_SESSION",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = SessionResponse.class))),
            @ApiResponse(responseCode = "400", description = "Error de validación en los campos",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permitida la autenticación por SESSION",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<SessionResponse> sessionLogin(
            @Parameter(description = "Credenciales del usuario", required = true)
            @Valid @RequestBody LoginRequest req,
            HttpServletRequest request, HttpServletResponse response) {
        SessionResponse sessionResp = authService.sessionLogin(req, request.getRemoteAddr());

        Cookie cookie = new Cookie("NOMINA_SESSION", sessionResp.getSessionId());
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setMaxAge(86400);
        response.addCookie(cookie);

        return ResponseEntity.ok(sessionResp);
    }

    @PostMapping("/session/logout")
    @Operation(summary = "Cerrar sesión",
            description = "Invalida la sesión actual. Se puede enviar el ID de sesión vía header X-Session-Id o cookie NOMINA_SESSION.")
    @SecurityRequirement(name = "sessionAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sesión cerrada exitosamente",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {"message": "Sesión cerrada exitosamente"}
                                    """))),
            @ApiResponse(responseCode = "401", description = "No autenticado — sesión no proporcionada o inválida",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<Map<String, String>> sessionLogout(
            @Parameter(description = "ID de sesión vía header", example = "550e8400-e29b-41d4-a716-446655440000")
            @RequestHeader(value = "X-Session-Id", required = false) String sessionId,
            @Parameter(description = "ID de sesión vía cookie (alternativa al header)")
            @CookieValue(value = "NOMINA_SESSION", required = false) String cookieSession,
            HttpServletResponse response) {
        String sid = sessionId != null ? sessionId : cookieSession;
        if (sid != null) {
            authService.sessionLogout(sid);
            Cookie cookie = new Cookie("NOMINA_SESSION", "");
            cookie.setMaxAge(0);
            cookie.setPath("/");
            response.addCookie(cookie);
        }
        return ResponseEntity.ok(Map.of("message", "Sesión cerrada exitosamente"));
    }

    @PostMapping("/oauth2/token")
    @Operation(summary = "Obtener token OAuth2",
            description = "Client Credentials flow. Envíe client_id + client_secret para obtener un Bearer token OAuth2. Solo grant_type=client_credentials está soportado. Cliente de prueba: client_nomina_app_2024 / secret_nomina_2024_xyz")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Token OAuth2 generado exitosamente",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = OAuth2TokenResponse.class))),
            @ApiResponse(responseCode = "400", description = "Error de validación o grant_type no soportado",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Client ID o secret inválidos",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {"status": 401, "error": "Unauthorized", "message": "Credenciales de cliente OAuth2 inválidas"}
                                    """))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<OAuth2TokenResponse> oauth2Token(
            @Parameter(description = "Credenciales del cliente OAuth2", required = true)
            @Valid @RequestBody OAuth2TokenRequest req, HttpServletRequest request) {
        return ResponseEntity.ok(authService.oauth2Token(req, request.getRemoteAddr()));
    }

    @PostMapping("/oauth2/clients")
    @Operation(summary = "Crear cliente OAuth2",
            description = "Registra una nueva aplicación OAuth2 y retorna client_id y client_secret. Requiere autenticación previa con JWT Bearer token. El client_secret solo se muestra una vez.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cliente OAuth2 creado exitosamente",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = OAuth2ClientResponse.class))),
            @ApiResponse(responseCode = "400", description = "Error de validación en los campos",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "No autenticado — se requiere Bearer token JWT",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<OAuth2ClientResponse> createOAuth2Client(
            @Parameter(description = "Datos del nuevo cliente OAuth2", required = true)
            @Valid @RequestBody OAuth2ClientRequest req) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof NominaAuthentication nominaAuth) {
            return ResponseEntity.status(HttpStatus.CREATED).body(
                    authService.createOAuth2Client(req, nominaAuth.getUser()));
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    @GetMapping("/me")
    @Operation(summary = "Información del usuario autenticado",
            description = "Retorna información del usuario actual y el método de autenticación usado. Funciona con CUALQUIER método de auth (JWT, API_KEY, BASIC, SESSION, OAUTH2).")
    @SecurityRequirement(name = "bearerAuth")
    @SecurityRequirement(name = "apiKeyAuth")
    @SecurityRequirement(name = "sessionAuth")
    @SecurityRequirement(name = "basicAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Información del usuario obtenida exitosamente",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = AuthMeResponse.class))),
            @ApiResponse(responseCode = "401", description = "No autenticado — ningún método de autenticación válido proporcionado",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<AuthMeResponse> me() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof NominaAuthentication nominaAuth) {
            return ResponseEntity.ok(AuthMeResponse.builder()
                    .user(authService.toUserInfo(nominaAuth.getUser()))
                    .authMethod(nominaAuth.getAuthMethod())
                    .oauthScopes(nominaAuth.getOauthScopes())
                    .build());
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    @GetMapping("/types")
    @Operation(summary = "Listar tipos de autenticación",
            description = "Retorna todos los tipos de autenticación disponibles en el sistema con sus características. No requiere autenticación.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de tipos de autenticación obtenida exitosamente",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    [{"id": 1, "code": "BASIC", "name": "HTTP Basic Auth", "description": "Header Authorization: Basic base64(user:pass)", "isActive": true}]
                                    """))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<List<Map<String, Object>>> getAuthTypes() {
        return ResponseEntity.ok(authService.getAuthTypesInfo());
    }
}