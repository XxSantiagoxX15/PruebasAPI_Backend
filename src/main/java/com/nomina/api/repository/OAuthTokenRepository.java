package com.nomina.api.repository;

import com.nomina.api.model.entity.OAuthToken;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface OAuthTokenRepository extends JpaRepository<OAuthToken, Long> {
    Optional<OAuthToken> findByAccessToken(String accessToken);
}
