package com.nomina.api.repository;

import com.nomina.api.model.entity.Employee;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    Page<Employee> findByCompanyIdAndIsActiveTrue(Long companyId, Pageable pageable);
    List<Employee> findByCompanyIdAndIsActiveTrue(Long companyId);
}
