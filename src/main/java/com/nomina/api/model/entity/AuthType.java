package com.nomina.api.model.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "auth_types")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class AuthType {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(name = "is_active")
    private Boolean isActive = true;
}
