package com.nomina.api.service;

import com.nomina.api.model.entity.AuditLog;
import com.nomina.api.model.entity.User;
import com.nomina.api.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public void log(User user, String action, String resource, String resourceId, String details, String ipAddress, String authMethod) {
        AuditLog log = AuditLog.builder()
                .userId(user != null ? user.getId() : null)
                .username(user != null ? user.getUsername() : "anonymous")
                .action(action)
                .resource(resource)
                .resourceId(resourceId)
                .details(details != null ? "{\"message\":\"" + details.replace("\"", "\\\"") + "\"}" : null)
                .ipAddress(ipAddress)
                .authMethod(authMethod)
                .build();
        auditLogRepository.save(log);
    }

    public Page<AuditLog> findAll(Pageable pageable) {
        return auditLogRepository.findAll(pageable);
    }

    public Page<AuditLog> findByUsername(String username, Pageable pageable) {
        return auditLogRepository.findByUsernameOrderByCreatedAtDesc(username, pageable);
    }
}
