package com.nomina.api.repository;

import com.nomina.api.model.entity.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findByPlanillaId(Long planillaId);
    Page<Transaction> findByPlanillaId(Long planillaId, Pageable pageable);
    Page<Transaction> findByEmployeeId(Long employeeId, Pageable pageable);

    @Modifying
    @Query("DELETE FROM Transaction t WHERE t.planilla.id = :planillaId")
    void deleteByPlanillaId(Long planillaId);
}
