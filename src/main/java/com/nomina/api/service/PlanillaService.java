package com.nomina.api.service;

import com.nomina.api.exception.*;
import com.nomina.api.model.dto.BusinessDtos.*;
import com.nomina.api.model.entity.*;
import com.nomina.api.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class PlanillaService {

    private final PlanillaRepository planillaRepository;
    private final TransactionRepository transactionRepository;
    private final EmployeeRepository employeeRepository;
    private final CompanyRepository companyRepository;

    // Colombian payroll constants
    private static final BigDecimal SALUD_EMPLEADO = new BigDecimal("0.04");
    private static final BigDecimal PENSION_EMPLEADO = new BigDecimal("0.04");
    private static final BigDecimal SALUD_PATRONAL = new BigDecimal("0.0850");
    private static final BigDecimal PENSION_PATRONAL = new BigDecimal("0.12");
    private static final BigDecimal ARL_PATRONAL = new BigDecimal("0.00522");
    private static final BigDecimal CAJA_PATRONAL = new BigDecimal("0.04");
    private static final BigDecimal ICBF_PATRONAL = new BigDecimal("0.03");
    private static final BigDecimal SENA_PATRONAL = new BigDecimal("0.02");
    private static final BigDecimal AUXILIO_TRANSPORTE_2024 = new BigDecimal("162000");
    private static final BigDecimal SMMLV_2024 = new BigDecimal("1300000");
    private static final BigDecimal TOPE_AUXILIO = SMMLV_2024.multiply(new BigDecimal("2"));

    public Page<PlanillaResponse> findAll(Pageable pageable) {
        return planillaRepository.findAll(pageable).map(this::toResponse);
    }

    public Page<PlanillaResponse> findByCompany(Long companyId, Pageable pageable) {
        return planillaRepository.findByCompanyId(companyId, pageable).map(this::toResponse);
    }

    public PlanillaResponse findById(Long id) {
        return toResponseWithTransactions(getEntity(id));
    }

    @Transactional
    public PlanillaResponse create(PlanillaRequest req, String createdBy) {
        Company company = companyRepository.findById(req.getCompanyId())
                .orElseThrow(() -> new ResourceNotFoundException("Empresa", "id", req.getCompanyId()));

        String code = "PL-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM")) +
                "-" + String.format("%04d", planillaRepository.count() + 1);

        Planilla planilla = Planilla.builder()
                .code(code)
                .type(Planilla.PlanillaType.valueOf(req.getType()))
                .status(Planilla.PlanillaStatus.BORRADOR)
                .company(company)
                .periodStart(req.getPeriodStart())
                .periodEnd(req.getPeriodEnd())
                .paymentDate(req.getPaymentDate())
                .totalDevengado(BigDecimal.ZERO)
                .totalDeducciones(BigDecimal.ZERO)
                .totalNeto(BigDecimal.ZERO)
                .totalAportes(BigDecimal.ZERO)
                .employeeCount(0)
                .notes(req.getNotes())
                .createdBy(createdBy)
                .build();
        return toResponse(planillaRepository.save(planilla));
    }

    @Transactional
    public PlanillaResponse changeStatus(Long id, PlanillaStatusRequest req, String approvedBy) {
        Planilla planilla = getEntity(id);
        Planilla.PlanillaStatus newStatus = Planilla.PlanillaStatus.valueOf(req.getNewStatus());

        validateStatusTransition(planilla.getStatus(), newStatus);

        planilla.setStatus(newStatus);
        if (newStatus == Planilla.PlanillaStatus.APROBADA || newStatus == Planilla.PlanillaStatus.PAGADA) {
            planilla.setApprovedBy(approvedBy);
        }
        if (req.getNotes() != null) {
            planilla.setNotes(req.getNotes());
        }

        return toResponse(planillaRepository.save(planilla));
    }

    @Transactional
    public PayrollSummary generatePayroll(GeneratePayrollRequest req) {
        Planilla planilla = getEntity(req.getPlanillaId());
        if (planilla.getStatus() != Planilla.PlanillaStatus.BORRADOR) {
            throw new BusinessException("Solo se puede generar nómina en planillas en estado BORRADOR");
        }

        // Delete existing transactions for recalculation
        transactionRepository.deleteByPlanillaId(planilla.getId());

        List<Employee> employees;
        if (req.getEmployeeIds() != null && !req.getEmployeeIds().isEmpty()) {
            employees = employeeRepository.findAllById(req.getEmployeeIds());
        } else {
            employees = employeeRepository.findByCompanyIdAndIsActiveTrue(planilla.getCompany().getId());
        }

        boolean includeTransport = req.getIncludeTransportAllowance() != null && req.getIncludeTransportAllowance();

        BigDecimal totalDevengado = BigDecimal.ZERO;
        BigDecimal totalDeducciones = BigDecimal.ZERO;
        BigDecimal totalAportes = BigDecimal.ZERO;
        List<EmployeePayrollDetail> details = new ArrayList<>();

        for (Employee emp : employees) {
            EmployeePayrollDetail detail = calculateEmployeePayroll(planilla, emp, includeTransport);
            details.add(detail);
            totalDevengado = totalDevengado.add(detail.getTotalDevengado());
            totalDeducciones = totalDeducciones.add(detail.getTotalDeducciones());
            totalAportes = totalAportes.add(detail.getTotalAportesPatronales());
        }

        BigDecimal totalNeto = totalDevengado.subtract(totalDeducciones);
        planilla.setTotalDevengado(totalDevengado);
        planilla.setTotalDeducciones(totalDeducciones);
        planilla.setTotalNeto(totalNeto);
        planilla.setTotalAportes(totalAportes);
        planilla.setEmployeeCount(employees.size());
        planillaRepository.save(planilla);

        return PayrollSummary.builder()
                .planillaId(planilla.getId())
                .planillaCode(planilla.getCode())
                .employeesProcessed(employees.size())
                .totalDevengado(totalDevengado)
                .totalDeducciones(totalDeducciones)
                .totalNeto(totalNeto)
                .totalAportesPatronales(totalAportes)
                .details(details)
                .build();
    }

    private EmployeePayrollDetail calculateEmployeePayroll(Planilla planilla, Employee emp, boolean includeTransport) {
        BigDecimal salario = emp.getBaseSalary();

        // Auxilio de transporte (solo si salario <= 2 SMMLV)
        BigDecimal auxTransporte = BigDecimal.ZERO;
        if (includeTransport && salario.compareTo(TOPE_AUXILIO) <= 0) {
            auxTransporte = AUXILIO_TRANSPORTE_2024;
        }

        BigDecimal totalDevengado = salario.add(auxTransporte);

        // Deducciones empleado
        BigDecimal saludEmp = salario.multiply(SALUD_EMPLEADO).setScale(0, RoundingMode.HALF_UP);
        BigDecimal pensionEmp = salario.multiply(PENSION_EMPLEADO).setScale(0, RoundingMode.HALF_UP);
        BigDecimal totalDeducciones = saludEmp.add(pensionEmp);
        BigDecimal neto = totalDevengado.subtract(totalDeducciones);

        // Aportes patronales
        BigDecimal saludPat = salario.multiply(SALUD_PATRONAL).setScale(0, RoundingMode.HALF_UP);
        BigDecimal pensionPat = salario.multiply(PENSION_PATRONAL).setScale(0, RoundingMode.HALF_UP);
        BigDecimal arlPat = salario.multiply(ARL_PATRONAL).setScale(0, RoundingMode.HALF_UP);
        BigDecimal cajaPat = salario.multiply(CAJA_PATRONAL).setScale(0, RoundingMode.HALF_UP);
        BigDecimal icbfPat = salario.multiply(ICBF_PATRONAL).setScale(0, RoundingMode.HALF_UP);
        BigDecimal senaPat = salario.multiply(SENA_PATRONAL).setScale(0, RoundingMode.HALF_UP);
        BigDecimal totalAportes = saludPat.add(pensionPat).add(arlPat).add(cajaPat).add(icbfPat).add(senaPat);

        String empName = emp.getFirstName() + " " + emp.getLastName();

        // Create transactions
        createTransaction(planilla, emp, "DEVENGADO", "SALARIO", "Salario base", salario, false);
        if (auxTransporte.compareTo(BigDecimal.ZERO) > 0) {
            createTransaction(planilla, emp, "DEVENGADO", "AUXILIO_TRANSPORTE", "Auxilio de transporte", auxTransporte, false);
        }
        createTransaction(planilla, emp, "DEDUCCION", "SALUD", "Aporte salud empleado (4%)", saludEmp, true);
        createTransaction(planilla, emp, "DEDUCCION", "PENSION", "Aporte pensión empleado (4%)", pensionEmp, true);
        createTransaction(planilla, emp, "APORTE_PATRONAL", "SALUD_PATRONAL", "Aporte salud patronal (8.5%)", saludPat, false);
        createTransaction(planilla, emp, "APORTE_PATRONAL", "PENSION_PATRONAL", "Aporte pensión patronal (12%)", pensionPat, false);
        createTransaction(planilla, emp, "APORTE_PATRONAL", "ARL", "ARL (0.522%)", arlPat, false);
        createTransaction(planilla, emp, "APORTE_PATRONAL", "CAJA", "Caja de compensación (4%)", cajaPat, false);
        createTransaction(planilla, emp, "APORTE_PATRONAL", "ICBF", "ICBF (3%)", icbfPat, false);
        createTransaction(planilla, emp, "APORTE_PATRONAL", "SENA", "SENA (2%)", senaPat, false);

        return EmployeePayrollDetail.builder()
                .employeeId(emp.getId()).employeeName(empName)
                .salarioBase(salario).auxilioTransporte(auxTransporte)
                .totalDevengado(totalDevengado)
                .saludEmpleado(saludEmp).pensionEmpleado(pensionEmp)
                .totalDeducciones(totalDeducciones).netoAPagar(neto)
                .saludPatronal(saludPat).pensionPatronal(pensionPat)
                .arlPatronal(arlPat).cajaPatronal(cajaPat)
                .icbfPatronal(icbfPat).senaPatronal(senaPat)
                .totalAportesPatronales(totalAportes)
                .build();
    }

    private void createTransaction(Planilla planilla, Employee emp, String type, String category, String concept, BigDecimal amount, boolean isDeduction) {
        String ref = "TX-" + planilla.getCode() + "-" + emp.getId() + "-" + category;
        Transaction tx = Transaction.builder()
                .planilla(planilla).employee(emp)
                .type(Transaction.TransactionType.valueOf(type))
                .category(category).concept(concept)
                .amount(amount).isDeduction(isDeduction)
                .reference(ref)
                .status(Transaction.TransactionStatus.GENERADA)
                .build();
        transactionRepository.save(tx);
    }

    private void validateStatusTransition(Planilla.PlanillaStatus current, Planilla.PlanillaStatus next) {
        if (next == Planilla.PlanillaStatus.ANULADA) return; // Can always cancel

        Map<Planilla.PlanillaStatus, Planilla.PlanillaStatus> validTransitions = Map.of(
                Planilla.PlanillaStatus.BORRADOR, Planilla.PlanillaStatus.EN_REVISION,
                Planilla.PlanillaStatus.EN_REVISION, Planilla.PlanillaStatus.APROBADA,
                Planilla.PlanillaStatus.APROBADA, Planilla.PlanillaStatus.PAGADA
        );

        if (validTransitions.get(current) != next) {
            throw new BusinessException(String.format("Transición inválida: %s → %s", current, next));
        }
    }

    @Transactional
    public void delete(Long id) {
        Planilla p = getEntity(id);
        if (p.getStatus() != Planilla.PlanillaStatus.BORRADOR) {
            throw new BusinessException("Solo se pueden eliminar planillas en estado BORRADOR");
        }
        transactionRepository.deleteByPlanillaId(id);
        planillaRepository.delete(p);
    }

    private Planilla getEntity(Long id) {
        return planillaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Planilla", "id", id));
    }

    private PlanillaResponse toResponse(Planilla p) {
        return PlanillaResponse.builder()
                .id(p.getId()).code(p.getCode())
                .type(p.getType().name()).status(p.getStatus().name())
                .companyId(p.getCompany().getId()).companyName(p.getCompany().getName())
                .periodStart(p.getPeriodStart()).periodEnd(p.getPeriodEnd())
                .paymentDate(p.getPaymentDate())
                .totalDevengado(p.getTotalDevengado()).totalDeducciones(p.getTotalDeducciones())
                .totalNeto(p.getTotalNeto()).totalAportes(p.getTotalAportes())
                .employeeCount(p.getEmployeeCount()).notes(p.getNotes())
                .createdBy(p.getCreatedBy()).approvedBy(p.getApprovedBy())
                .createdAt(p.getCreatedAt())
                .build();
    }

    private PlanillaResponse toResponseWithTransactions(Planilla p) {
        PlanillaResponse resp = toResponse(p);
        List<Transaction> txs = transactionRepository.findByPlanillaId(p.getId());
        resp.setTransactions(txs.stream().map(this::txToResponse).toList());
        return resp;
    }

    private TransactionResponse txToResponse(Transaction tx) {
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
