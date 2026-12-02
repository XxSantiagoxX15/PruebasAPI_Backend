package com.nomina.api.scheduler;

import com.nomina.api.model.entity.Payment;
import com.nomina.api.model.entity.Payment.PaymentStatus;
import com.nomina.api.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Scheduler que automáticamente expira pagos PENDING que superen los 5 minutos.
 * Se ejecuta cada 60 segundos.
 * Los pagos expirados quedan en estado EXPIRED y la planilla vuelve a estar
 * disponible para un nuevo intento de pago.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentExpirationScheduler {

    private final PaymentRepository paymentRepository;

    @Scheduled(fixedRate = 60_000) // Cada 60 segundos
    @Transactional
    public void expireOldPendingPayments() {
        LocalDateTime now = LocalDateTime.now();

        List<Payment> expiredPayments = paymentRepository
                .findByStatusAndExpiresAtBefore(PaymentStatus.PENDING, now);

        if (!expiredPayments.isEmpty()) {
            log.info("Expirando {} pago(s) pendiente(s) que superaron el tiempo límite", expiredPayments.size());

            for (Payment payment : expiredPayments) {
                payment.setStatus(PaymentStatus.EXPIRED);
                paymentRepository.save(payment);

                log.info("Pago expirado: session={}, planilla={}, creado={}, expiración={}",
                        payment.getPaymentSessionId(),
                        payment.getPlanilla().getCode(),
                        payment.getCreatedAt(),
                        payment.getExpiresAt());
            }
        }
    }
}
