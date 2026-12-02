package com.nomina.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api")
@Tag(name = "Sistema", description = "Health check e información del sistema")
public class HealthController {

    @GetMapping("/health")
    @Operation(summary = "Health check")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "timestamp", LocalDateTime.now().toString(),
                "service", "Nómina API"
        ));
    }

    @GetMapping("/info")
    @Operation(summary = "Información del sistema", description = "Retorna info sobre la API, tipos de autenticación disponibles y credenciales de prueba.")
    public ResponseEntity<Map<String, Object>> info() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("name", "Sistema de Nómina - API REST");
        info.put("version", "1.0.0");
        info.put("description", "API de gestión de nómina colombiana con 5 tipos de autenticación definidos por rol");

        Map<String, Object> authTypes = new LinkedHashMap<>();
        authTypes.put("BASIC", "Authorization: Basic base64(user:pass)");
        authTypes.put("API_KEY", "Header X-API-Key o query param ?api_key=");
        authTypes.put("JWT", "POST /api/auth/login → Authorization: Bearer <token>");
        authTypes.put("OAUTH2", "POST /api/auth/oauth2/token → Authorization: Bearer oauth2_<token>");
        authTypes.put("SESSION", "POST /api/auth/session/login → Header X-Session-Id o Cookie NOMINA_SESSION");
        info.put("authTypes", authTypes);

        List<Map<String, Object>> testUsers = List.of(
                Map.of("user", "admin", "pass", "admin123", "role", "ADMIN", "auth", "ALL 5 methods"),
                Map.of("user", "contador", "pass", "contador123", "role", "CONTADOR", "auth", "BASIC, API_KEY, JWT"),
                Map.of("user", "usuario", "pass", "user123", "role", "USUARIO", "auth", "JWT, SESSION"),
                Map.of("user", "auditor", "pass", "auditor123", "role", "AUDITOR", "auth", "API_KEY only")
        );
        info.put("testUsers", testUsers);

        Map<String, String> swagger = Map.of(
                "ui", "/swagger-ui.html",
                "json", "/v3/api-docs",
                "yaml", "/v3/api-docs.yaml"
        );
        info.put("swagger", swagger);

        return ResponseEntity.ok(info);
    }
}
