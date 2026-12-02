package com.nomina.api.service;

import com.nomina.api.exception.BusinessException;
import com.nomina.api.model.dto.BusinessDtos.*;
import com.nomina.api.model.entity.OtpVerification;
import com.nomina.api.model.entity.Payment;
import com.nomina.api.repository.OtpVerificationRepository;
import com.nomina.api.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class OtpService {

    private final OtpVerificationRepository otpRepository;
    private final PaymentRepository paymentRepository;

    @Value("${app.otp.expiration-minutes:5}")
    private int otpExpirationMinutes;

    @Value("${app.otp.max-attempts:3}")
    private int maxAttempts;

    @Value("${app.otp.code-length:6}")
    private int codeLength;

    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * Genera y envía un OTP para pagos por billetera digital (Nequi/Daviplata).
     * En producción se enviaría por SMS; en desarrollo se envía por email simulado y se loguea en consola.
     */
    @Transactional
    public OtpSendResponse sendOtp(OtpSendRequest request) {
        // Validar que el pago existe y está pendiente
        Payment payment = paymentRepository.findByPaymentSessionId(request.getPaymentSessionId())
                .orElseThrow(() -> new BusinessException("Sesión de pago no encontrada: " + request.getPaymentSessionId()));

        if (payment.getStatus() != Payment.PaymentStatus.PENDING) {
            throw new BusinessException("El pago no está en estado PENDING. Estado actual: " + payment.getStatus());
        }

        // Validar que el método de pago sea wallet
        String method = payment.getPaymentMethod();
        if (!"NEQUI".equalsIgnoreCase(method) && !"DAVIPLATA".equalsIgnoreCase(method)) {
            throw new BusinessException("OTP solo es requerido para pagos por NEQUI o DAVIPLATA. Método actual: " + method);
        }

        // Validar wallet type coincide
        if (!method.equalsIgnoreCase(request.getWalletType())) {
            throw new BusinessException("El tipo de billetera no coincide con el método de pago registrado");
        }

        // Generar código OTP
        String otpCode = generateOtpCode();

        // Guardar en BD
        OtpVerification otp = OtpVerification.builder()
                .paymentSessionId(request.getPaymentSessionId())
                .phoneNumber(request.getPhoneNumber())
                .otpCode(otpCode)
                .walletType(request.getWalletType().toUpperCase())
                .verified(false)
                .attempts(0)
                .expiresAt(LocalDateTime.now().plusMinutes(otpExpirationMinutes))
                .build();

        otpRepository.save(otp);

        // Enviar OTP (simular SMS con log + intentar email)
        sendOtpNotification(request.getPhoneNumber(), otpCode, request.getWalletType());

        // Enmascarar teléfono para respuesta
        String maskedPhone = maskPhoneNumber(request.getPhoneNumber());

        log.info("═══════════════════════════════════════════════════════");
        log.info("  OTP ENVIADO - {} ", request.getWalletType().toUpperCase());
        log.info("  Teléfono: {}", request.getPhoneNumber());
        log.info("  Código OTP: {}", otpCode);
        log.info("  Sesión: {}", request.getPaymentSessionId());
        log.info("  Expira en: {} minutos", otpExpirationMinutes);
        log.info("═══════════════════════════════════════════════════════");

        return OtpSendResponse.builder()
                .message("Código OTP enviado a " + maskedPhone + " vía " + request.getWalletType().toUpperCase())
                .maskedPhone(maskedPhone)
                .expiresInSeconds(otpExpirationMinutes * 60)
                .walletType(request.getWalletType().toUpperCase())
                .paymentSessionId(request.getPaymentSessionId())
                .otpCode(otpCode)
                .build();
    }

    /**
     * Verifica el código OTP ingresado por el usuario.
     */
    @Transactional
    public OtpVerifyResponse verifyOtp(OtpVerifyRequest request) {
        OtpVerification otp = otpRepository
                .findTopByPaymentSessionIdAndWalletTypeOrderByCreatedAtDesc(
                        request.getPaymentSessionId(), request.getWalletType().toUpperCase())
                .orElseThrow(() -> new BusinessException(
                        "No se encontró OTP para la sesión " + request.getPaymentSessionId()
                                + ". Solicite uno nuevo."));

        // Verificar si ya fue verificado
        if (otp.getVerified()) {
            return OtpVerifyResponse.builder()
                    .verified(true)
                    .message("El OTP ya fue verificado previamente")
                    .paymentSessionId(request.getPaymentSessionId())
                    .build();
        }

        // Verificar expiración
        if (otp.isExpired()) {
            return OtpVerifyResponse.builder()
                    .verified(false)
                    .message("El código OTP ha expirado. Solicite uno nuevo.")
                    .paymentSessionId(request.getPaymentSessionId())
                    .build();
        }

        // Verificar intentos máximos
        if (otp.hasMaxAttempts()) {
            return OtpVerifyResponse.builder()
                    .verified(false)
                    .message("Se ha excedido el número máximo de intentos (" + maxAttempts + "). Solicite un nuevo código.")
                    .paymentSessionId(request.getPaymentSessionId())
                    .build();
        }

        // Incrementar intentos
        otp.setAttempts(otp.getAttempts() + 1);

        // Verificar código
        if (otp.getOtpCode().equals(request.getOtpCode())) {
            otp.setVerified(true);
            otp.setVerifiedAt(LocalDateTime.now());
            otpRepository.save(otp);

            log.info("OTP verificado exitosamente para sesión: {}", request.getPaymentSessionId());

            return OtpVerifyResponse.builder()
                    .verified(true)
                    .message("Código OTP verificado correctamente. Puede confirmar el pago.")
                    .paymentSessionId(request.getPaymentSessionId())
                    .build();
        } else {
            otpRepository.save(otp);
            int remaining = maxAttempts - otp.getAttempts();

            log.warn("OTP incorrecto para sesión: {}. Intentos restantes: {}", request.getPaymentSessionId(), remaining);

            return OtpVerifyResponse.builder()
                    .verified(false)
                    .message("Código OTP incorrecto. Intentos restantes: " + remaining)
                    .paymentSessionId(request.getPaymentSessionId())
                    .build();
        }
    }

    /**
     * Verifica si existe un OTP verificado para una sesión de pago.
     */
    public boolean hasVerifiedOtp(String paymentSessionId) {
        return otpRepository.findTopByPaymentSessionIdAndVerifiedTrueOrderByCreatedAtDesc(paymentSessionId)
                .isPresent();
    }

    private String generateOtpCode() {
        int max = (int) Math.pow(10, codeLength);
        int code = secureRandom.nextInt(max);
        return String.format("%0" + codeLength + "d", code);
    }

    private void sendOtpNotification(String phoneNumber, String otpCode, String walletType) {
        // En modo pruebas: el OTP se retorna directamente en la respuesta del API.
        // En producción se integraría con un servicio SMS real (Twilio, AWS SNS, etc.)
        log.info("📱 [MODO PRUEBAS] OTP {} enviado a +57{} vía {}", otpCode, phoneNumber, walletType.toUpperCase());
    }

    private String maskPhoneNumber(String phone) {
        if (phone == null || phone.length() < 4) return "****";
        // Limpiar espacios y caracteres
        String clean = phone.replaceAll("[^0-9+]", "");
        if (clean.length() <= 4) return "****" + clean;
        return clean.substring(0, clean.length() - 4).replaceAll("[0-9]", "*")
                + clean.substring(clean.length() - 4);
    }
}