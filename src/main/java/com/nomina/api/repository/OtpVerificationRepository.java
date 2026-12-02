package com.nomina.api.repository;

import com.nomina.api.model.entity.OtpVerification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface OtpVerificationRepository extends JpaRepository<OtpVerification, Long> {

    Optional<OtpVerification> findTopByPaymentSessionIdAndWalletTypeOrderByCreatedAtDesc(
            String paymentSessionId, String walletType);

    Optional<OtpVerification> findTopByPaymentSessionIdAndVerifiedTrueOrderByCreatedAtDesc(
            String paymentSessionId);
}
