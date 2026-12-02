package com.nomina.api.repository;

import com.nomina.api.model.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByPaymentSessionId(String paymentSessionId);
    Optional<Payment> findByPlanillaIdAndStatusNot(Long planillaId, Payment.PaymentStatus status);
    Optional<Payment> findByPlanillaIdAndStatusIn(Long planillaId, java.util.Collection<Payment.PaymentStatus> statuses);
    java.util.List<Payment> findByStatusAndExpiresAtBefore(Payment.PaymentStatus status, java.time.LocalDateTime dateTime);
}