package com.nomina.api.model.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "planillas")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Planilla {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @Column(name = "period_start", nullable = false)
    private LocalDate periodStart;

    @Column(name = "period_end", nullable = false)
    private LocalDate periodEnd;

    @Column(name = "payment_date")
    private LocalDate paymentDate;

    @Enumerated(EnumType.STRING)
    private PlanillaType type = PlanillaType.MENSUAL;

    @Enumerated(EnumType.STRING)
    private PlanillaStatus status = PlanillaStatus.BORRADOR;

    @Column(name = "total_devengado", precision = 15, scale = 2)
    private BigDecimal totalDevengado = BigDecimal.ZERO;

    @Column(name = "total_deducciones", precision = 15, scale = 2)
    private BigDecimal totalDeducciones = BigDecimal.ZERO;

    @Column(name = "total_neto", precision = 15, scale = 2)
    private BigDecimal totalNeto = BigDecimal.ZERO;

    @Column(name = "total_aportes", precision = 15, scale = 2)
    private BigDecimal totalAportes = BigDecimal.ZERO;

    @Column(name = "employee_count")
    private Integer employeeCount = 0;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_by", length = 50)
    private String createdBy;

    @Column(name = "approved_by", length = 50)
    private String approvedBy;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    void prePersist() { createdAt = updatedAt = LocalDateTime.now(); }

    @PreUpdate
    void preUpdate() { updatedAt = LocalDateTime.now(); }

    public enum PlanillaType { MENSUAL, QUINCENAL, PRIMA, CESANTIAS, VACACIONES, LIQUIDACION }
    public enum PlanillaStatus { BORRADOR, EN_REVISION, APROBADA, PAGADA, ANULADA }
}
