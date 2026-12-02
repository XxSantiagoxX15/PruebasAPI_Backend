package com.nomina.api.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.*;
import java.util.List;
import java.util.Map;

public class AuthDtos {

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "RegisterRequest", description = "Solicitud de registro de nuevo usuario. El sistema asigna automáticamente un API Key y los métodos de autenticación permitidos según el rol.")
    public static class RegisterRequest {

        @NotBlank(message = "El username es obligatorio")
        @Size(min = 3, max = 50, message = "El username debe tener entre 3 y 50 caracteres")
        @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "El username solo puede contener letras, números, puntos, guiones y guiones bajos")
        @Schema(description = "Nombre de usuario único para login", example = "jperez", maxLength = 50, minLength = 3,
                pattern = "^[a-zA-Z0-9._-]+$", requiredMode = Schema.RequiredMode.REQUIRED)
        private String username;

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 6, max = 100, message = "La contraseña debe tener entre 6 y 100 caracteres")
        @Schema(description = "Contraseña del usuario (mínimo 6 caracteres, se almacena con BCrypt)", example = "SecurePass123!", maxLength = 100, minLength = 6, format = "password", requiredMode = Schema.RequiredMode.REQUIRED)
        private String password;

        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El email debe ser válido")
        @Size(max = 150, message = "El email no puede exceder 150 caracteres")
        @Schema(description = "Correo electrónico único del usuario", example = "jperez@empresa.com", maxLength = 150, format = "email", requiredMode = Schema.RequiredMode.REQUIRED)
        private String email;

        @NotBlank(message = "El nombre completo es obligatorio")
        @Size(min = 2, max = 200, message = "El nombre completo debe tener entre 2 y 200 caracteres")
        @Schema(description = "Nombre completo del usuario", example = "Juan Pérez", maxLength = 200, requiredMode = Schema.RequiredMode.REQUIRED)
        private String fullName;

        @Schema(description = "Código del rol a asignar. ADMIN=todos los métodos auth, CONTADOR=BASIC+API_KEY+JWT, USUARIO=JWT+SESSION, AUDITOR=API_KEY",
                example = "USUARIO", maxLength = 20, allowableValues = {"ADMIN", "CONTADOR", "USUARIO", "AUDITOR"}, defaultValue = "USUARIO")
        private String roleCode;

        @Schema(description = "ID de la empresa a la que se asocia el usuario (opcional)", example = "1", type = "integer", format = "int64")
        private Long companyId;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "LoginRequest", description = "Solicitud de inicio de sesión con credenciales")
    public static class LoginRequest {

        @NotBlank(message = "El username es obligatorio")
        @Schema(description = "Nombre de usuario", example = "admin", maxLength = 50, requiredMode = Schema.RequiredMode.REQUIRED)
        private String username;

        @NotBlank(message = "La contraseña es obligatoria")
        @Schema(description = "Contraseña del usuario", example = "admin123", maxLength = 100, format = "password", requiredMode = Schema.RequiredMode.REQUIRED)
        private String password;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "TokenResponse", description = "Respuesta de autenticación JWT exitosa. Incluye access y refresh tokens.")
    public static class TokenResponse {
        @Schema(description = "Token JWT de acceso (Bearer)", example = "eyJhbGciOiJIUzUxMiJ9...", type = "string")
        private String accessToken;
        @Schema(description = "Token de refresco para renovar el access token", example = "eyJhbGciOiJIUzUxMiJ9...", type = "string")
        private String refreshToken;
        @Schema(description = "Tipo de token (siempre Bearer)", example = "Bearer", maxLength = 10)
        private String tokenType;
        @Schema(description = "Tiempo de expiración en segundos", example = "3600", type = "integer", format = "int64")
        private long expiresIn;
        @Schema(description = "Información del usuario autenticado")
        private UserInfo user;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "OAuth2TokenRequest", description = "Solicitud de token OAuth2 con client credentials")
    public static class OAuth2TokenRequest {

        @NotBlank(message = "El grant_type es obligatorio")
        @Schema(description = "Tipo de concesión OAuth2", example = "client_credentials", maxLength = 30,
                allowableValues = {"client_credentials"}, requiredMode = Schema.RequiredMode.REQUIRED)
        private String grantType;

        @NotBlank(message = "El client_id es obligatorio")
        @Schema(description = "Identificador del cliente OAuth2", example = "client_nomina_app_2024", maxLength = 100, requiredMode = Schema.RequiredMode.REQUIRED)
        private String clientId;

        @NotBlank(message = "El client_secret es obligatorio")
        @Schema(description = "Secreto del cliente OAuth2", example = "secret_nomina_2024_xyz", maxLength = 200, format = "password", requiredMode = Schema.RequiredMode.REQUIRED)
        private String clientSecret;

        @Schema(description = "Scopes solicitados (separados por espacio)", example = "read write", maxLength = 500)
        private String scope;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "OAuth2TokenResponse", description = "Respuesta de token OAuth2")
    public static class OAuth2TokenResponse {
        @Schema(description = "Token de acceso OAuth2", example = "eyJhbGciOiJIUzUxMiJ9...", type = "string")
        private String accessToken;
        @Schema(description = "Tipo de token", example = "Bearer", maxLength = 10)
        private String tokenType;
        @Schema(description = "Tiempo de expiración en segundos", example = "3600", type = "integer", format = "int64")
        private long expiresIn;
        @Schema(description = "Scopes concedidos", example = "read write")
        private String scope;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "OAuth2ClientRequest", description = "Solicitud de registro de cliente OAuth2")
    public static class OAuth2ClientRequest {

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede exceder 100 caracteres")
        @Schema(description = "Nombre descriptivo de la aplicación cliente", example = "Mi App de Nómina", maxLength = 100, requiredMode = Schema.RequiredMode.REQUIRED)
        private String name;

        @Schema(description = "Scopes permitidos (separados por espacio)", example = "read write", maxLength = 500)
        private String scopes;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "OAuth2ClientResponse", description = "Respuesta con credenciales del cliente OAuth2 recién creado")
    public static class OAuth2ClientResponse {
        @Schema(description = "ID de cliente generado", example = "client_nomina_app_2024", maxLength = 100)
        private String clientId;
        @Schema(description = "Secreto de cliente generado (mostrado solo una vez)", example = "secret_nomina_2024_xyz", maxLength = 200)
        private String clientSecret;
        @Schema(description = "Scopes asignados", example = "read write")
        private String scopes;
        @Schema(description = "Mensaje de confirmación", example = "Cliente OAuth2 creado exitosamente")
        private String message;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "SessionResponse", description = "Respuesta de autenticación por sesión")
    public static class SessionResponse {
        @Schema(description = "ID de sesión generado (UUID)", example = "550e8400-e29b-41d4-a716-446655440000", maxLength = 36)
        private String sessionId;
        @Schema(description = "Fecha y hora de expiración de la sesión", example = "2024-12-01T18:30:00", type = "string", format = "date-time")
        private String expiresAt;
        @Schema(description = "Información del usuario")
        private UserInfo user;
        @Schema(description = "Mensaje de confirmación", example = "Sesión creada exitosamente")
        private String message;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "UserInfo", description = "Información resumida del usuario autenticado")
    public static class UserInfo {
        @Schema(description = "ID del usuario", example = "1", type = "integer", format = "int64")
        private Long id;
        @Schema(description = "Nombre de usuario", example = "admin", maxLength = 50)
        private String username;
        @Schema(description = "Email", example = "admin@nomina.com", maxLength = 150)
        private String email;
        @Schema(description = "Nombre completo", example = "Administrador del Sistema", maxLength = 200)
        private String fullName;
        @Schema(description = "Código del rol asignado", example = "ADMIN", maxLength = 20, allowableValues = {"ADMIN", "CONTADOR", "USUARIO", "AUDITOR"})
        private String role;
        @Schema(description = "Métodos de autenticación permitidos para este rol", example = "[\"BASIC\", \"API_KEY\", \"JWT\", \"OAUTH2\", \"SESSION\"]")
        private List<String> allowedAuthTypes;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "RegisterResponse", description = "Respuesta de registro exitoso con credenciales e instrucciones de autenticación")
    public static class RegisterResponse {
        @Schema(description = "Mensaje de confirmación", example = "Usuario registrado exitosamente")
        private String message;
        @Schema(description = "Información del usuario creado")
        private UserInfo user;
        @Schema(description = "API Key generada automáticamente (solo se muestra una vez)", example = "nk_a1b2c3d4e5f6g7h8i9j0", maxLength = 100)
        private String apiKey;
        @Schema(description = "Instrucciones de autenticación por cada método permitido para el rol", example = "{\"JWT\": \"POST /api/auth/login con username/password\", \"API_KEY\": \"Header X-API-Key: <apiKey>\"}")
        private Map<String, String> authInstructions;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "AuthMeResponse", description = "Respuesta del endpoint /auth/me con información de la sesión actual")
    public static class AuthMeResponse {
        @Schema(description = "Información del usuario autenticado")
        private UserInfo user;
        @Schema(description = "Método de autenticación utilizado en esta solicitud", example = "JWT", allowableValues = {"BASIC", "API_KEY", "JWT", "OAUTH2", "SESSION"})
        private String authMethod;
        @Schema(description = "Scopes OAuth2 (solo si auth method es OAUTH2)", example = "[\"read\", \"write\"]")
        private List<String> oauthScopes;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "RefreshRequest", description = "Solicitud de renovación de token JWT")
    public static class RefreshRequest {

        @NotBlank(message = "El refresh token es obligatorio")
        @Schema(description = "Refresh token obtenido en el login original", example = "eyJhbGciOiJIUzUxMiJ9...", requiredMode = Schema.RequiredMode.REQUIRED)
        private String refreshToken;
    }
}
