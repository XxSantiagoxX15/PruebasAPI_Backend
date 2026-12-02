package com.nomina.api.service;

import com.nomina.api.exception.*;
import com.nomina.api.model.dto.BusinessDtos.*;
import com.nomina.api.model.entity.Company;
import com.nomina.api.repository.CompanyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CompanyService {

    private final CompanyRepository companyRepository;

    public Page<CompanyResponse> findAll(Pageable pageable) {
        return companyRepository.findAll(pageable).map(this::toResponse);
    }

    public CompanyResponse findById(Long id) {
        return toResponse(getEntity(id));
    }

    @Transactional
    public CompanyResponse create(CompanyRequest req) {
        if (companyRepository.findByNit(req.getNit()).isPresent()) {
            throw new BusinessException("Ya existe una empresa con NIT: " + req.getNit());
        }
        Company company = Company.builder()
                .name(req.getName()).nit(req.getNit())
                .address(req.getAddress()).phone(req.getPhone())
                .email(req.getEmail()).sector(req.getSector())
                .build();
        return toResponse(companyRepository.save(company));
    }

    @Transactional
    public CompanyResponse update(Long id, CompanyRequest req) {
        Company company = getEntity(id);
        company.setName(req.getName());
        company.setNit(req.getNit());
        company.setAddress(req.getAddress());
        company.setPhone(req.getPhone());
        company.setEmail(req.getEmail());
        company.setSector(req.getSector());
        return toResponse(companyRepository.save(company));
    }

    @Transactional
    public void delete(Long id) {
        Company company = getEntity(id);
        companyRepository.delete(company);
    }

    private Company getEntity(Long id) {
        return companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Empresa", "id", id));
    }

    private CompanyResponse toResponse(Company c) {
        return CompanyResponse.builder()
                .id(c.getId()).name(c.getName()).nit(c.getNit())
                .address(c.getAddress()).phone(c.getPhone())
                .email(c.getEmail()).sector(c.getSector())
                .createdAt(c.getCreatedAt())
                .build();
    }
}
