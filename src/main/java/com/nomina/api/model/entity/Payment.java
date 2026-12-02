package com.nomina.api.model.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Payment {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "payment_session_id", nullable = false, unique = true, length = 50)
    private String paymentSessionId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "planilla_id", nullable = false)
    private Planilla planilla;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(length = 3, nullable = false)
    private String currency = "COP";

    @Column(name = "payment_method", length = 30, nullable = false)
    private String paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status = PaymentStatus.PENDING;

    @Column(name = "card_holder_name", length = 100)
    private String cardHolderName;

    @Column(name = "card_last_four", length = 4)
    private String cardLastFour;

    @Column(name = "authorization_code", length = 30)
    private String authorizationCode;

    @Column(name = "transaction_reference", length = 50)
    private String transactionReference;

    @Column(name = "return_url", length = 500)
    private String returnUrl;

    @Column(name = "created_by", length = 50)
    private String createdBy;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @PrePersist
    void prePersist() {
        createdAt = LocalDateTime.now();
        expiresAt = createdAt.plusMinutes(5);
    }

    public enum PaymentStatus { PENDING, PROCESSING, COMPLETED, FAILED, EXPIRED }
}