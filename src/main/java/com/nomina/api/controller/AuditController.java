package com.nomina.api.controller;

import com.nomina.api.exception.GlobalExceptionHandler.ErrorResponse;
import com.nomina.api.model.dto.BusinessDtos.AuditLogResponse;
import com.nomina.api.model.entity.AuditLog;
import com.nomina.api.service.AuditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
@Tag(name = "Auditoría", description = "Consulta de logs de auditoría")
@SecurityRequirement(name = "bearerAuth")
@SecurityRequirement(name = "apiKeyAuth")
@SecurityRequirement(name = "sessionAuth")
@SecurityRequirement(name = "basicAuth")
public class AuditController {

    private final AuditService auditService;

    @GetMapping
    @Operation(summary = "Listar logs de auditoría")
    @PreAuthorize("hasAnyRole('ADMIN','AUDITOR')")
    public ResponseEntity<Page<AuditLogResponse>> findAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(auditService.findAll(PageRequest.of(page, size, Sort.by("createdAt").descending())).map(this::toResponse));
    }

    @GetMapping("/user/{username}")
    @Operation(summary = "Logs por usuario")
    @PreAuthorize("hasAnyRole('ADMIN','AUDITOR')")
    public ResponseEntity<Page<AuditLogResponse>> findByUser(
            @PathVariable String username,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(auditService.findByUsername(username, PageRequest.of(page, size)).map(this::toResponse));
    }

    private AuditLogResponse toResponse(AuditLog log) {
        return AuditLogResponse.builder()
                .id(log.getId()).userId(log.getUserId())
                .username(log.getUsername()).action(log.getAction())
                .resource(log.getResource()).resourceId(log.getResourceId())
                .details(log.getDetails()).ipAddress(log.getIpAddress())
                .authMethod(log.getAuthMethod()).createdAt(log.getCreatedAt())
                .build();
    }
}