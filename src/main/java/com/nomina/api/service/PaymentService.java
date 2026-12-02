package com.nomina.api.service;

import com.nomina.api.exception.BusinessException;
import com.nomina.api.exception.ResourceNotFoundException;
import com.nomina.api.model.dto.BusinessDtos.*;
import com.nomina.api.model.entity.Payment;
import com.nomina.api.model.entity.Payment.PaymentStatus;
import com.nomina.api.model.entity.Planilla;
import com.nomina.api.model.entity.Planilla.PlanillaStatus;
import com.nomina.api.repository.PaymentRepository;
import com.nomina.api.repository.PlanillaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PlanillaRepository planillaRepository;
    private final OtpService otpService;

    @Transactional
    public PaymentInitResponse initiatePayment(PaymentInitRequest request, String username) {
        Planilla planilla = planillaRepository.findById(request.getPlanillaId())
                .orElseThrow(() -> new ResourceNotFoundException("Planilla no encontrada con ID: " + request.getPlanillaId()));

        if (planilla.getStatus() != PlanillaStatus.APROBADA) {
            throw new BusinessException("Solo se pueden pagar planillas en estado APROBADA. Estado actual: " + planilla.getStatus());
        }

        // Check no active payment exists — only PENDING and PROCESSING block a new payment
        // FAILED, EXPIRED, COMPLETED leave the planilla free (COMPLETED won't reach here since planilla would be PAGADA)
        paymentRepository.findByPlanillaIdAndStatusIn(
                planilla.getId(), List.of(PaymentStatus.PENDING, PaymentStatus.PROCESSING)
        ).ifPresent(p -> {
            // Si el pago pendiente ya expiró por tiempo pero el scheduler no lo marcó aún → expirarlo on-demand
            if (p.getExpiresAt() != null && p.getExpiresAt().isBefore(LocalDateTime.now())) {
                p.setStatus(PaymentStatus.EXPIRED);
                paymentRepository.save(p);
                return; // Expirado → la planilla queda libre
            }
            throw new BusinessException("Ya existe un pago pendiente para esta planilla. Session: " + p.getPaymentSessionId());
        });

        String sessionId = "PAY-" + java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd").format(LocalDate.now())
                + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        Payment payment = Payment.builder()
                .paymentSessionId(sessionId)
                .planilla(planilla)
                .amount(planilla.getTotalNeto())
                .currency("COP")
                .paymentMethod(request.getPaymentMethod())
                .status(PaymentStatus.PENDING)
                .returnUrl(request.getReturnUrl())
                .createdBy(username)
                .build();

        payment = paymentRepository.save(payment);

        return PaymentInitResponse.builder()
                .paymentSessionId(payment.getPaymentSessionId())
                .gatewayUrl("/payment-gateway/" + payment.getPaymentSessionId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(payment.getStatus().name())
                .expiresAt(payment.getExpiresAt())
                .planillaCode(planilla.getCode())
                .companyName(planilla.getCompany().getName())
                .build();
    }

    @Transactional
    public PaymentConfirmResponse confirmPayment(PaymentConfirmRequest request) {
        Payment payment = paymentRepository.findByPaymentSessionId(request.getPaymentSessionId())
                .orElseThrow(() -> new ResourceNotFoundException("Sesión de pago no encontrada: " + request.getPaymentSessionId()));

        if (payment.getStatus() != PaymentStatus.PENDING && payment.getStatus() != PaymentStatus.PROCESSING) {
            throw new BusinessException("El pago no está en estado válido para confirmar. Estado: " + payment.getStatus());
        }

        if (payment.getExpiresAt().isBefore(LocalDateTime.now())) {
            payment.setStatus(PaymentStatus.EXPIRED);
            paymentRepository.save(payment);
            return PaymentConfirmResponse.builder()
                    .paymentSessionId(payment.getPaymentSessionId())
                    .paymentId(payment.getId())
                    .status("EXPIRED")
                    .message("La sesión de pago ha expirado. Inicie un nuevo pago.")
                    .planillaId(payment.getPlanilla().getId())
                    .planillaStatus(payment.getPlanilla().getStatus().name())
                    .build();
        }

        // Para billeteras digitales, verificar que el OTP fue validado
        String method = payment.getPaymentMethod();
        if ("NEQUI".equalsIgnoreCase(method) || "DAVIPLATA".equalsIgnoreCase(method)) {
            if (!otpService.hasVerifiedOtp(request.getPaymentSessionId())) {
                throw new BusinessException("Debe verificar el OTP antes de confirmar el pago por " + method.toUpperCase()
                        + ". Use POST /api/payments/otp/send y luego POST /api/payments/otp/verify");
            }
        }

        // Simulate payment processing (always succeeds in simulation)
        boolean paymentSuccess = simulatePaymentProcessing(request);

        if (paymentSuccess) {
            String authCode = "AUTH-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            String txnRef = "TXN-" + java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd").format(LocalDate.now())
                    + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

            payment.setStatus(PaymentStatus.COMPLETED);
            payment.setAuthorizationCode(authCode);
            payment.setTransactionReference(txnRef);
            payment.setPaidAt(LocalDateTime.now());

            if (request.getCardHolderName() != null) {
                payment.setCardHolderName(request.getCardHolderName());
            }
            if (request.getCardNumber() != null && request.getCardNumber().length() >= 4) {
                payment.setCardLastFour(request.getCardNumber().substring(request.getCardNumber().length() - 4));
            }

            paymentRepository.save(payment);

            // Update planilla to PAGADA
            Planilla planilla = payment.getPlanilla();
            planilla.setStatus(PlanillaStatus.PAGADA);
            planilla.setPaymentDate(LocalDate.now());
            planillaRepository.save(planilla);

            return PaymentConfirmResponse.builder()
                    .paymentSessionId(payment.getPaymentSessionId())
                    .paymentId(payment.getId())
                    .status("COMPLETED")
                    .authorizationCode(authCode)
                    .transactionReference(txnRef)
                    .amountPaid(payment.getAmount())
                    .paidAt(payment.getPaidAt())
                    .planillaId(planilla.getId())
                    .planillaStatus("PAGADA")
                    .message("Pago procesado exitosamente. Planilla " + planilla.getCode() + " marcada como PAGADA.")
                    .build();
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            paymentRepository.save(payment);

            return PaymentConfirmResponse.builder()
                    .paymentSessionId(payment.getPaymentSessionId())
                    .paymentId(payment.getId())
                    .status("FAILED")
                    .message("El pago fue rechazado. Intente con otro medio de pago.")
                    .planillaId(payment.getPlanilla().getId())
                    .planillaStatus(payment.getPlanilla().getStatus().name())
                    .build();
        }
    }

    private static final java.util.Set<String> VALID_METHODS = java.util.Set.of(
            "CREDIT_CARD", "DEBIT_CARD", "PSE", "BANK_TRANSFER", "NEQUI", "DAVIPLATA"
    );

    @Transactional
    public PaymentStatusResponse updatePaymentMethod(String sessionId, String paymentMethod) {
        Payment payment = paymentRepository.findByPaymentSessionId(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Sesión de pago no encontrada: " + sessionId));

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new BusinessException("Solo se puede actualizar el método en estado PENDING. Estado actual: " + payment.getStatus());
        }

        String methodUpper = paymentMethod.toUpperCase().trim();
        if (!VALID_METHODS.contains(methodUpper)) {
            throw new BusinessException("Método de pago inválido: " + paymentMethod
                    + ". Métodos válidos: " + String.join(", ", VALID_METHODS));
        }

        payment.setPaymentMethod(methodUpper);
        paymentRepository.save(payment);

        return PaymentStatusResponse.builder()
                .paymentSessionId(payment.getPaymentSessionId())
                .status(payment.getStatus().name())
                .amount(payment.getAmount())
                .paymentMethod(payment.getPaymentMethod())
                .planillaCode(payment.getPlanilla().getCode())
                .createdAt(payment.getCreatedAt())
                .paidAt(payment.getPaidAt())
                .transactionReference(payment.getTransactionReference())
                .build();
    }

    public PaymentStatusResponse getPaymentStatus(String sessionId) {
        Payment payment = paymentRepository.findByPaymentSessionId(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Sesión de pago no encontrada: " + sessionId));

        return PaymentStatusResponse.builder()
                .paymentSessionId(payment.getPaymentSessionId())
                .status(payment.getStatus().name())
                .amount(payment.getAmount())
                .paymentMethod(payment.getPaymentMethod())
                .planillaCode(payment.getPlanilla().getCode())
                .createdAt(payment.getCreatedAt())
                .paidAt(payment.getPaidAt())
                .transactionReference(payment.getTransactionReference())
                .build();
    }

    /**
     * Simula el procesamiento del pago.
     * En un entorno real, aquí se integraría con una pasarela como PSE, Wompi, PayU, etc.
     * Para la simulación, siempre retorna true (pago exitoso).
     * Para simular fallos, se puede usar el número de tarjeta 4000000000000002.
     */
    private boolean simulatePaymentProcessing(PaymentConfirmRequest request) {
        // Simulate a failed card for testing
        if (request.getCardNumber() != null && request.getCardNumber().equals("4000000000000002")) {
            return false;
        }
        // Simulate network delay (in real world)
        return true;
    }
}