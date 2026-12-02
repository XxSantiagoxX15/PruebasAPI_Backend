package com.nomina.api.repository;

import com.nomina.api.model.entity.AuthType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AuthTypeRepository extends JpaRepository<AuthType, Long> {
    Optional<AuthType> findByCode(String code);
    List<AuthType> findByIsActiveTrue();
}
