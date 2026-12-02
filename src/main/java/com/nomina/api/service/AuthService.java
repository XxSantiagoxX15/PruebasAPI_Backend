package com.nomina.api.service;

import com.nomina.api.exception.*;
import com.nomina.api.model.dto.AuthDtos.*;
import com.nomina.api.model.entity.*;
import com.nomina.api.repository.*;
import com.nomina.api.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AuthTypeRepository authTypeRepository;
    private final OAuthClientRepository oauthClientRepository;
    private final OAuthTokenRepository oauthTokenRepository;
    private final UserSessionRepository sessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuditService auditService;

    // ── Register ──
    @Transactional
    public RegisterResponse register(RegisterRequest req) {
        if (userRepository.findByUsername(req.getUsername()).isPresent()) {
            throw new BusinessException("El nombre de usuario ya existe");
        }
        if (userRepository.findByEmail(req.getEmail()).isPresent()) {
            throw new BusinessException("El email ya está registrado");
        }

        String roleCode = req.getRoleCode() != null ? req.getRoleCode() : "USUARIO";
        Role role = roleRepository.findByCode(roleCode)
                .orElseThrow(() -> new ResourceNotFoundException("Rol", "code", roleCode));

        String apiKey = "nk_" + UUID.randomUUID().toString().replace("-", "");

        User user = User.builder()
                .username(req.getUsername())
                .passwordHash(passwordEncoder.encode(req.getPassword()))
                .email(req.getEmail())
                .fullName(req.getFullName())
                .role(role)
                .apiKey(apiKey)
                .isActive(true)
                .build();

        if (req.getCompanyId() != null) {
            user.setCompany(Company.builder().id(req.getCompanyId()).build());
        }

        user = userRepository.save(user);

        List<String> allowedAuth = role.getAllowedAuthTypes().stream()
                .map(AuthType::getCode).collect(Collectors.toList());

        Map<String, String> instructions = new LinkedHashMap<>();
        if (allowedAuth.contains("BASIC")) instructions.put("BASIC", "Authorization: Basic base64(username:password)");
        if (allowedAuth.contains("API_KEY")) instructions.put("API_KEY", "Header X-API-Key: " + apiKey);
        if (allowedAuth.contains("JWT")) instructions.put("JWT", "POST /api/auth/login → Bearer token");
        if (allowedAuth.contains("OAUTH2")) instructions.put("OAUTH2", "POST /api/auth/oauth2/token → Bearer oauth2_token");
        if (allowedAuth.contains("SESSION")) instructions.put("SESSION", "POST /api/auth/session/login → X-Session-Id header or NOMINA_SESSION cookie");

        return RegisterResponse.builder()
                .message("Usuario registrado exitosamente")
                .user(toUserInfo(user))
                .apiKey(allowedAuth.contains("API_KEY") ? apiKey : null)
                .authInstructions(instructions)
                .build();
    }

    // ── Login (JWT) ──
    @Transactional
    public TokenResponse login(LoginRequest req, String ipAddress) {
        User user = userRepository.findByUsernameAndIsActiveTrue(req.getUsername())
                .orElseThrow(() -> new BusinessException("Credenciales inválidas"));

        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            throw new BusinessException("Credenciales inválidas");
        }

        validateAuthType(user, "JWT");

        String accessToken = jwtTokenProvider.generateAccessToken(
                user.getUsername(), user.getId(), user.getRole().getCode(), null);
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getUsername());

        user.setLastLogin(LocalDateTime.now());
        userRepository.save(user);

        auditService.log(user, "LOGIN", "auth", null, "Login JWT exitoso", ipAddress, "JWT");

        return TokenResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(86400)
                .user(toUserInfo(user))
                .build();
    }

    // ── Refresh Token ──
    public TokenResponse refresh(String refreshToken) {
        if (!jwtTokenProvider.validateToken(refreshToken)) {
            throw new BusinessException("Refresh token inválido o expirado");
        }
        if (!"refresh".equals(jwtTokenProvider.getTokenType(refreshToken))) {
            throw new BusinessException("Token no es de tipo refresh");
        }

        String username = jwtTokenProvider.getUsernameFromToken(refreshToken);
        User user = userRepository.findByUsernameAndIsActiveTrue(username)
                .orElseThrow(() -> new BusinessException("Usuario no encontrado"));

        String newAccess = jwtTokenProvider.generateAccessToken(
                user.getUsername(), user.getId(), user.getRole().getCode(), null);
        String newRefresh = jwtTokenProvider.generateRefreshToken(user.getUsername());

        return TokenResponse.builder()
                .accessToken(newAccess)
                .refreshToken(newRefresh)
                .tokenType("Bearer")
                .expiresIn(86400)
                .user(toUserInfo(user))
                .build();
    }

    // ── Basic Auth validation ──
    @Transactional
    public User validateBasicAuth(String username, String password, String ipAddress) {
        User user = userRepository.findByUsernameAndIsActiveTrue(username)
                .orElseThrow(() -> new BusinessException("Credenciales inválidas"));
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new BusinessException("Credenciales inválidas");
        }
        validateAuthType(user, "BASIC");
        auditService.log(user, "AUTH", "auth", null, "Autenticación Basic exitosa", ipAddress, "BASIC");
        return user;
    }

    // ── OAuth2 ──
    @Transactional
    public OAuth2TokenResponse oauth2Token(OAuth2TokenRequest req, String ipAddress) {
        if (!"client_credentials".equals(req.getGrantType())) {
            throw new BusinessException("grant_type no soportado. Use: client_credentials");
        }

        OAuthClient client = oauthClientRepository.findByClientId(req.getClientId())
                .orElseThrow(() -> new BusinessException("Client ID inválido"));

        if (!passwordEncoder.matches(req.getClientSecret(), client.getClientSecretHash())) {
            throw new BusinessException("Client secret inválido");
        }

        User user = client.getUser();
        validateAuthType(user, "OAUTH2");

        String scope = req.getScope() != null ? req.getScope() : client.getScopes();
        String token = "oauth2_" + UUID.randomUUID().toString().replace("-", "");

        OAuthToken oauthToken = OAuthToken.builder()
                .accessToken(token)
                .clientId(client.getClientId())
                .user(user)
                .scopes(scope)
                .expiresAt(LocalDateTime.now().plusHours(1))
                .build();
        oauthTokenRepository.save(oauthToken);

        auditService.log(user, "OAUTH2_TOKEN", "auth", null, "Token OAuth2 generado", ipAddress, "OAUTH2");

        return OAuth2TokenResponse.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .expiresIn(3600)
                .scope(scope)
                .build();
    }

    @Transactional
    public OAuth2ClientResponse createOAuth2Client(OAuth2ClientRequest req, User user) {
        validateAuthType(user, "OAUTH2");

        String clientId = "client_" + UUID.randomUUID().toString().substring(0, 8);
        String clientSecret = UUID.randomUUID().toString().replace("-", "");

        OAuthClient client = OAuthClient.builder()
                .clientId(clientId)
                .clientSecretHash(passwordEncoder.encode(clientSecret))
                .name(req.getName())
                .scopes(req.getScopes() != null ? req.getScopes() : "read write")
                .user(user)
                .build();
        oauthClientRepository.save(client);

        return OAuth2ClientResponse.builder()
                .clientId(clientId)
                .clientSecret(clientSecret)
                .scopes(client.getScopes())
                .message("¡Guarde el client_secret! No se puede recuperar después.")
                .build();
    }

    // ── Session ──
    @Transactional
    public SessionResponse sessionLogin(LoginRequest req, String ipAddress) {
        User user = userRepository.findByUsernameAndIsActiveTrue(req.getUsername())
                .orElseThrow(() -> new BusinessException("Credenciales inválidas"));
        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            throw new BusinessException("Credenciales inválidas");
        }
        validateAuthType(user, "SESSION");

        String sessionId = "sess_" + UUID.randomUUID().toString().replace("-", "");
        UserSession session = UserSession.builder()
                .sessionId(sessionId)
                .user(user)
                .expiresAt(LocalDateTime.now().plusHours(24))
                .build();
        sessionRepository.save(session);

        auditService.log(user, "SESSION_LOGIN", "auth", null, "Sesión creada", ipAddress, "SESSION");

        return SessionResponse.builder()
                .sessionId(sessionId)
                .expiresAt(session.getExpiresAt().toString())
                .user(toUserInfo(user))
                .message("Use el sessionId en header X-Session-Id o cookie NOMINA_SESSION")
                .build();
    }

    @Transactional
    public void sessionLogout(String sessionId) {
        sessionRepository.findBySessionId(sessionId)
                .ifPresent(sessionRepository::delete);
    }

    // ── Auth Types info ──
    public List<Map<String, Object>> getAuthTypesInfo() {
        return authTypeRepository.findByIsActiveTrue().stream()
                .map(at -> {
                    Map<String, Object> info = new LinkedHashMap<>();
                    info.put("code", at.getCode());
                    info.put("name", at.getName());
                    info.put("description", at.getDescription());
                    return info;
                }).collect(Collectors.toList());
    }

    // ── Helpers ──
    public void validateAuthType(User user, String authTypeCode) {
        if (!user.canUseAuthType(authTypeCode)) {
            throw new UnauthorizedAuthTypeException(user.getUsername(), authTypeCode, user.getRole().getCode());
        }
    }

    public UserInfo toUserInfo(User user) {
        List<String> allowedAuth = user.getRole().getAllowedAuthTypes().stream()
                .map(AuthType::getCode).collect(Collectors.toList());

        return UserInfo.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .role(user.getRole().getCode())
                .allowedAuthTypes(allowedAuth)
                .build();
    }
}
