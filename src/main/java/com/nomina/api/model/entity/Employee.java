package com.nomina.api.model.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "employees")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Employee {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "document_number", nullable = false, unique = true, length = 20)
    private String documentNumber;

    @Column(name = "document_type", length = 5)
    @Enumerated(EnumType.STRING)
    private DocumentType documentType = DocumentType.CC;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    private String email;
    private String phone;

    @Column(nullable = false, length = 150)
    private String position;

    @Column(nullable = false, length = 100)
    private String department;

    @Column(name = "base_salary", nullable = false, precision = 15, scale = 2)
    private BigDecimal baseSalary;

    @Column(name = "hire_date", nullable = false)
    private LocalDate hireDate;

    @Column(name = "contract_type")
    @Enumerated(EnumType.STRING)
    private ContractType contractType = ContractType.INDEFINIDO;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "bank_name")
    private String bankName;

    @Column(name = "bank_account_type", length = 20)
    private String bankAccountType;

    @Column(name = "bank_account_number", length = 30)
    private String bankAccountNumber;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    void prePersist() { createdAt = updatedAt = LocalDateTime.now(); }

    @PreUpdate
    void preUpdate() { updatedAt = LocalDateTime.now(); }

    public enum DocumentType { CC, CE, TI, PP, NIT }
    public enum ContractType { INDEFINIDO, FIJO, OBRA_LABOR, PRESTACION_SERVICIOS }
}
