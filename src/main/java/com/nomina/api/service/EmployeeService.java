package com.nomina.api.service;

import com.nomina.api.exception.*;
import com.nomina.api.model.dto.BusinessDtos.*;
import com.nomina.api.model.entity.*;
import com.nomina.api.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final CompanyRepository companyRepository;

    public Page<EmployeeResponse> findAll(Pageable pageable) {
        return employeeRepository.findAll(pageable).map(this::toResponse);
    }

    public Page<EmployeeResponse> findByCompany(Long companyId, Pageable pageable) {
        return employeeRepository.findByCompanyIdAndIsActiveTrue(companyId, pageable).map(this::toResponse);
    }

    public EmployeeResponse findById(Long id) {
        return toResponse(getEntity(id));
    }

    @Transactional
    public EmployeeResponse create(EmployeeRequest req) {
        Company company = companyRepository.findById(req.getCompanyId())
                .orElseThrow(() -> new ResourceNotFoundException("Empresa", "id", req.getCompanyId()));

        Employee emp = Employee.builder()
                .documentType(Employee.DocumentType.valueOf(req.getDocumentType()))
                .documentNumber(req.getDocumentNumber())
                .firstName(req.getFirstName()).lastName(req.getLastName())
                .email(req.getEmail()).phone(req.getPhone())
                .position(req.getPosition()).department(req.getDepartment())
                .baseSalary(req.getBaseSalary())
                .contractType(Employee.ContractType.valueOf(req.getContractType()))
                .hireDate(req.getHireDate())
                .bankName(req.getBankName())
                .bankAccountType(req.getBankAccountType())
                .bankAccountNumber(req.getBankAccountNumber())
                .company(company).isActive(true)
                .build();
        return toResponse(employeeRepository.save(emp));
    }

    @Transactional
    public EmployeeResponse update(Long id, EmployeeRequest req) {
        Employee emp = getEntity(id);
        emp.setDocumentType(Employee.DocumentType.valueOf(req.getDocumentType()));
        emp.setDocumentNumber(req.getDocumentNumber());
        emp.setFirstName(req.getFirstName());
        emp.setLastName(req.getLastName());
        emp.setEmail(req.getEmail());
        emp.setPhone(req.getPhone());
        emp.setPosition(req.getPosition());
        emp.setDepartment(req.getDepartment());
        emp.setBaseSalary(req.getBaseSalary());
        emp.setContractType(Employee.ContractType.valueOf(req.getContractType()));
        emp.setBankName(req.getBankName());
        emp.setBankAccountType(req.getBankAccountType());
        emp.setBankAccountNumber(req.getBankAccountNumber());
        return toResponse(employeeRepository.save(emp));
    }

    @Transactional
    public void delete(Long id) {
        Employee emp = getEntity(id);
        emp.setIsActive(false);
        employeeRepository.save(emp);
    }

    private Employee getEntity(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Empleado", "id", id));
    }

    private EmployeeResponse toResponse(Employee e) {
        return EmployeeResponse.builder()
                .id(e.getId())
                .documentType(e.getDocumentType().name())
                .documentNumber(e.getDocumentNumber())
                .firstName(e.getFirstName()).lastName(e.getLastName())
                .email(e.getEmail()).phone(e.getPhone())
                .position(e.getPosition()).department(e.getDepartment())
                .baseSalary(e.getBaseSalary())
                .contractType(e.getContractType().name())
                .hireDate(e.getHireDate()).endDate(e.getEndDate())
                .bankName(e.getBankName())
                .bankAccountType(e.getBankAccountType())
                .bankAccountNumber(e.getBankAccountNumber())
                .isActive(e.getIsActive())
                .companyId(e.getCompany().getId())
                .companyName(e.getCompany().getName())
                .build();
    }
}
