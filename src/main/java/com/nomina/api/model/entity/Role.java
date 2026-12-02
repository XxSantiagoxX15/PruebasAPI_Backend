package com.nomina.api.model.entity;

import jakarta.persistence.*;
import lombok.*;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "roles")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Role {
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

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "role_auth_types",
        joinColumns = @JoinColumn(name = "role_id"),
        inverseJoinColumns = @JoinColumn(name = "auth_type_id")
    )
    @Builder.Default
    private Set<AuthType> allowedAuthTypes = new HashSet<>();

    public boolean isAuthTypeAllowed(String authTypeCode) {
        return allowedAuthTypes.stream()
                .anyMatch(at -> at.getCode().equalsIgnoreCase(authTypeCode) && at.getIsActive());
    }
}
