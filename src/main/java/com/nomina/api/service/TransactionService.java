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
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final PlanillaRepository planillaRepository;
    private final EmployeeRepository employeeRepository;

    public Page<TransactionResponse> findAll(Pageable pageable) {
        return transactionRepository.findAll(pageable).map(this::toResponse);
    }

    public Page<TransactionResponse> findByPlanilla(Long planillaId, Pageable pageable) {
        return transactionRepository.findByPlanillaId(planillaId, pageable).map(this::toResponse);
    }

    public Page<TransactionResponse> findByEmployee(Long employeeId, Pageable pageable) {
        return transactionRepository.findByEmployeeId(employeeId, pageable).map(this::toResponse);
    }

    public TransactionResponse findById(Long id) {
        return toResponse(getEntity(id));
    }

    @Transactional
    public TransactionResponse create(TransactionRequest req) {
        Planilla planilla = planillaRepository.findById(req.getPlanillaId())
                .orElseThrow(() -> new ResourceNotFoundException("Planilla", "id", req.getPlanillaId()));
        Employee employee = employeeRepository.findById(req.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Empleado", "id", req.getEmployeeId()));

        if (planilla.getStatus() != Planilla.PlanillaStatus.BORRADOR) {
            throw new BusinessException("Solo se pueden agregar transacciones a planillas en estado BORRADOR");
        }

        String ref = "TX-" + planilla.getCode() + "-" + employee.getId() + "-" + System.currentTimeMillis();
        Transaction tx = Transaction.builder()
                .planilla(planilla).employee(employee)
                .type(Transaction.TransactionType.valueOf(req.getType()))
                .category(req.getCategory()).concept(req.getConcept())
                .amount(req.getAmount())
                .isDeduction(req.getIsDeduction() != null ? req.getIsDeduction() : false)
                .reference(ref)
                .status(Transaction.TransactionStatus.PENDIENTE)
                .notes(req.getNotes())
                .build();
        return toResponse(transactionRepository.save(tx));
    }

    @Transactional
    public void delete(Long id) {
        Transaction tx = getEntity(id);
        if (tx.getPlanilla().getStatus() != Planilla.PlanillaStatus.BORRADOR) {
            throw new BusinessException("Solo se pueden eliminar transacciones de planillas en estado BORRADOR");
        }
        transactionRepository.delete(tx);
    }

    private Transaction getEntity(Long id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transacción", "id", id));
    }

    private TransactionResponse toResponse(Transaction tx) {
        return TransactionResponse.builder()
                .id(tx.getId()).planillaId(tx.getPlanilla().getId())
                .employeeId(tx.getEmployee().getId())
                .employeeName(tx.getEmployee().getFirstName() + " " + tx.getEmployee().getLastName())
                .type(tx.getType().name()).category(tx.getCategory())
                .concept(tx.getConcept()).amount(tx.getAmount())
                .isDeduction(tx.getIsDeduction()).reference(tx.getReference())
                .status(tx.getStatus().name()).notes(tx.getNotes())
                .createdAt(tx.getCreatedAt())
                .build();
    }
}
