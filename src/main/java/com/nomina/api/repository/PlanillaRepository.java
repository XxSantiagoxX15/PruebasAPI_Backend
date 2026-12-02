package com.nomina.api.repository;

import com.nomina.api.model.entity.Planilla;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlanillaRepository extends JpaRepository<Planilla, Long> {
    Page<Planilla> findByCompanyId(Long companyId, Pageable pageable);
}
