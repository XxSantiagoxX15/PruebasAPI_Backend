package com.nomina.api.repository;

import com.nomina.api.model.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    Optional<User> findByUsernameAndIsActiveTrue(String username);
    Optional<User> findByApiKeyAndIsActiveTrue(String apiKey);
    Optional<User> findByEmail(String email);
}
