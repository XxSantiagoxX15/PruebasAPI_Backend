package com.nomina.api.controller;

import com.nomina.api.exception.GlobalExceptionHandler.ErrorResponse;
import com.nomina.api.model.dto.BusinessDtos.*;
import com.nomina.api.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
@Tag(name = "Transacciones", description = "CRUD de transacciones de nómina")
@SecurityRequirement(name = "bearerAuth")
@SecurityRequirement(name = "apiKeyAuth")
@SecurityRequirement(name = "sessionAuth")
@SecurityRequirement(name = "basicAuth")
public class TransactionController {

    private final TransactionService transactionService;

    @GetMapping
    @Operation(summary = "Listar transacciones")
    public ResponseEntity<Page<TransactionResponse>> findAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(transactionService.findAll(PageRequest.of(page, size)));
    }

    @GetMapping("/planilla/{planillaId}")
    @Operation(summary = "Transacciones por planilla")
    public ResponseEntity<Page<TransactionResponse>> findByPlanilla(
            @PathVariable Long planillaId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(transactionService.findByPlanilla(planillaId, PageRequest.of(page, size)));
    }

    @GetMapping("/employee/{employeeId}")
    @Operation(summary = "Transacciones por empleado")
    public ResponseEntity<Page<TransactionResponse>> findByEmployee(
            @PathVariable Long employeeId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(transactionService.findByEmployee(employeeId, PageRequest.of(page, size)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener transacción por ID")
    public ResponseEntity<TransactionResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(transactionService.findById(id));
    }

    @PostMapping
    @Operation(summary = "Crear transacción manual")
    @PreAuthorize("hasAnyRole('ADMIN','CONTADOR')")
    public ResponseEntity<TransactionResponse> create(@Valid @RequestBody TransactionRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(transactionService.create(req));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar transacción (solo planillas en BORRADOR)")
    @PreAuthorize("hasAnyRole('ADMIN','CONTADOR')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        transactionService.delete(id);
        return ResponseEntity.noContent().build();
    }
}