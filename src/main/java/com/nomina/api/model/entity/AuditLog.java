package com.nomina.api.model.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "audit_log")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    private String username;
    @Column(nullable = false) private String action;
    @Column(nullable = false) private String resource;
    @Column(name = "resource_id") private String resourceId;
    @Column(columnDefinition = "JSON") private String details;
    @Column(name = "ip_address") private String ipAddress;
    @Column(name = "auth_method") private String authMethod;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void prePersist() { createdAt = LocalDateTime.now(); }
}
