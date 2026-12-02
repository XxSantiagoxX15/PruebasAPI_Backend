package com.nomina.api.controller;

import com.nomina.api.exception.GlobalExceptionHandler.ErrorResponse;
import com.nomina.api.model.dto.BusinessDtos.*;
import com.nomina.api.service.PlanillaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/planillas")
@RequiredArgsConstructor
@Tag(name = "Planillas", description = "Gestión de planillas de nómina colombiana. Flujo de estados: BORRADOR → EN_REVISION → APROBADA → PAGADA (vía pasarela de pagos). ANULADA desde cualquier estado excepto PAGADA. Roles: lectura=todos, escritura=ADMIN/CONTADOR, eliminación=ADMIN.")
@SecurityRequirement(name = "bearerAuth")
@SecurityRequirement(name = "apiKeyAuth")
@SecurityRequirement(name = "sessionAuth")
@SecurityRequirement(name = "basicAuth")
public class PlanillaController {

    private final PlanillaService planillaService;

    @GetMapping
    @Operation(summary = "Listar todas las planillas con paginación",
            description = "Retorna todas las planillas del sistema, paginadas y ordenadas por fecha de creación descendente.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de planillas obtenida exitosamente"),
            @ApiResponse(responseCode = "401", description = "No autenticado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Método de autenticación no permitido para el rol",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<Page<PlanillaResponse>> findAll(
            @Parameter(description = "Número de página (base 0)", example = "0", schema = @Schema(type = "integer", minimum = "0", defaultValue = "0"))
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Tamaño de página (1-100)", example = "10", schema = @Schema(type = "integer", minimum = "1", maximum = "100", defaultValue = "10"))
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(planillaService.findAll(PageRequest.of(page, size)));
    }

    @GetMapping("/company/{companyId}")
    @Operation(summary = "Listar planillas de una empresa",
            description = "Retorna las planillas de una empresa específica, paginadas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de planillas de la empresa"),
            @ApiResponse(responseCode = "401", description = "No autenticado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Empresa no encontrada",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<Page<PlanillaResponse>> findByCompany(
            @Parameter(description = "ID de la empresa", required = true, example = "1",
                    schema = @Schema(type = "integer", format = "int64", minimum = "1"))
            @PathVariable Long companyId,
            @Parameter(description = "Número de página (base 0)", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Tamaño de página", example = "10") @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(planillaService.findByCompany(companyId, PageRequest.of(page, size)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener planilla con transacciones",
            description = "Retorna los datos completos de una planilla, incluyendo la lista de transacciones (movimientos) asociadas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Planilla encontrada con sus transacciones",
                    content = @Content(schema = @Schema(implementation = PlanillaResponse.class))),
            @ApiResponse(responseCode = "401", description = "No autenticado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Planilla no encontrada",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<PlanillaResponse> findById(
            @Parameter(description = "ID único de la planilla", required = true, example = "1",
                    schema = @Schema(type = "integer", format = "int64", minimum = "1"))
            @PathVariable Long id) {
        return ResponseEntity.ok(planillaService.findById(id));
    }

    @PostMapping
    @Operation(summary = "Crear planilla",
            description = "Crea una nueva planilla en estado BORRADOR. Se genera un código único automático (NOM-YYYY-MM-NNN). Requiere ADMIN o CONTADOR.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Planilla creada exitosamente en estado BORRADOR",
                    content = @Content(schema = @Schema(implementation = PlanillaResponse.class))),
            @ApiResponse(responseCode = "400", description = "Datos inválidos (fechas inconsistentes, empresa inexistente)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "No autenticado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Sin permisos — requiere ADMIN o CONTADOR",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Empresa no encontrada",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PreAuthorize("hasAnyRole('ADMIN','CONTADOR')")
    public ResponseEntity<PlanillaResponse> create(
            @Parameter(description = "Datos de la planilla a crear", required = true)
            @Valid @RequestBody PlanillaRequest req, Authentication auth) {
        String username = auth.getName();
        return ResponseEntity.status(HttpStatus.CREATED).body(planillaService.create(req, username));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Cambiar estado de planilla",
            description = "Cambia el estado de la planilla. Transiciones permitidas: BORRADOR→EN_REVISION, EN_REVISION→APROBADA, APROBADA→PAGADA (requiere pasarela de pagos), [cualquiera excepto PAGADA]→ANULADA. El cambio a PAGADA se realiza automáticamente cuando el pago es exitoso en la pasarela.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado cambiado exitosamente",
                    content = @Content(schema = @Schema(implementation = PlanillaResponse.class))),
            @ApiResponse(responseCode = "400", description = "Transición de estado no permitida (ej: BORRADOR→PAGADA)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "No autenticado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Sin permisos — requiere ADMIN o CONTADOR",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Planilla no encontrada",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflicto — planilla ya fue pagada o anulada",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PreAuthorize("hasAnyRole('ADMIN','CONTADOR')")
    public ResponseEntity<PlanillaResponse> changeStatus(
            @Parameter(description = "ID de la planilla", required = true, example = "1",
                    schema = @Schema(type = "integer", format = "int64", minimum = "1"))
            @PathVariable Long id,
            @Parameter(description = "Nuevo estado y comentario", required = true)
            @Valid @RequestBody PlanillaStatusRequest req,
            Authentication auth) {
        return ResponseEntity.ok(planillaService.changeStatus(id, req, auth.getName()));
    }

    @PostMapping("/generate-payroll")
    @Operation(summary = "Generar nómina automática",
            description = "Calcula automáticamente para cada empleado activo de la empresa: DEVENGADOS (salario base + auxilio de transporte si aplica), DEDUCCIONES (salud 4% + pensión 4% del empleado), APORTES PATRONALES (salud 8.5% + pensión 12% + ARL 0.522% + caja de compensación 4% + ICBF 3% + SENA 2%). El auxilio de transporte ($162,000 COP/2024) se incluye para empleados con salario ≤ 2 SMMLV ($2,600,000 COP).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Nómina generada exitosamente con detalle por empleado",
                    content = @Content(schema = @Schema(implementation = PayrollSummary.class))),
            @ApiResponse(responseCode = "400", description = "Planilla no está en estado BORRADOR o no tiene empleados",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "No autenticado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Sin permisos — requiere ADMIN o CONTADOR",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Planilla no encontrada",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PreAuthorize("hasAnyRole('ADMIN','CONTADOR')")
    public ResponseEntity<PayrollSummary> generatePayroll(
            @Parameter(description = "Parámetros de generación de nómina", required = true)
            @Valid @RequestBody GeneratePayrollRequest req) {
        return ResponseEntity.ok(planillaService.generatePayroll(req));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar planilla (solo BORRADOR)",
            description = "Elimina permanentemente una planilla. Solo permitido si la planilla está en estado BORRADOR. Requiere rol ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Planilla eliminada exitosamente"),
            @ApiResponse(responseCode = "400", description = "No se puede eliminar — planilla no está en estado BORRADOR",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "No autenticado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Sin permisos — requiere rol ADMIN",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Planilla no encontrada",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(
            @Parameter(description = "ID de la planilla a eliminar", required = true, example = "1",
                    schema = @Schema(type = "integer", format = "int64", minimum = "1"))
            @PathVariable Long id) {
        planillaService.delete(id);
        return ResponseEntity.noContent().build();
    }
}