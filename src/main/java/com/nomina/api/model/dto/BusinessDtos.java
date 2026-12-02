package com.nomina.api.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class BusinessDtos {

    // ══════════════════════════════════════════════════════════
    //  COMPANY
    // ══════════════════════════════════════════════════════════

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "CompanyRequest", description = "Solicitud de creación o actualización de empresa. Todos los campos de texto se validan por longitud máxima.")
    public static class CompanyRequest {

        @NotBlank(message = "El nombre es obligatorio")
        @Size(min = 2, max = 200, message = "El nombre debe tener entre 2 y 200 caracteres")
        @Schema(description = "Razón social de la empresa", example = "Empresa ABC S.A.S.", maxLength = 200, requiredMode = Schema.RequiredMode.REQUIRED)
        private String name;

        @NotBlank(message = "El NIT es obligatorio")
        @Size(min = 5, max = 20, message = "El NIT debe tener entre 5 y 20 caracteres")
        @Pattern(regexp = "^[0-9]+-[0-9]$", message = "Formato de NIT inválido. Ejemplo: 900123456-7")
        @Schema(description = "Número de Identificación Tributaria (NIT) único de la empresa", example = "900123456-7", maxLength = 20, pattern = "^[0-9]+-[0-9]$", requiredMode = Schema.RequiredMode.REQUIRED)
        private String nit;

        @Size(max = 300, message = "La dirección no puede exceder 300 caracteres")
        @Schema(description = "Dirección física de la empresa", example = "Calle 100 #15-20, Bogotá", maxLength = 300)
        private String address;

        @Size(max = 20, message = "El teléfono no puede exceder 20 caracteres")
        @Pattern(regexp = "^[+]?[0-9\\s()-]*$", message = "Formato de teléfono inválido")
        @Schema(description = "Teléfono de contacto", example = "+57 601 234 5678", maxLength = 20)
        private String phone;

        @Email(message = "El email debe ser válido")
        @Size(max = 150, message = "El email no puede exceder 150 caracteres")
        @Schema(description = "Correo electrónico corporativo", example = "info@empresa.com", maxLength = 150, format = "email")
        private String email;

        @Size(max = 100, message = "El sector no puede exceder 100 caracteres")
        @Schema(description = "Sector económico de la empresa", example = "Tecnología", maxLength = 100)
        private String sector;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "CompanyResponse", description = "Respuesta con datos de empresa")
    public static class CompanyResponse {
        @Schema(description = "ID único de la empresa", example = "1", type = "integer", format = "int64")
        private Long id;
        @Schema(description = "Razón social", example = "Empresa ABC S.A.S.", maxLength = 200)
        private String name;
        @Schema(description = "NIT de la empresa", example = "900123456-7", maxLength = 20)
        private String nit;
        @Schema(description = "Dirección física", example = "Calle 100 #15-20, Bogotá", maxLength = 300)
        private String address;
        @Schema(description = "Teléfono de contacto", example = "+57 601 234 5678", maxLength = 20)
        private String phone;
        @Schema(description = "Email corporativo", example = "info@empresa.com", maxLength = 150)
        private String email;
        @Schema(description = "Sector económico", example = "Tecnología", maxLength = 100)
        private String sector;
        @Schema(description = "Fecha de creación del registro", example = "2024-12-01T10:30:00", type = "string", format = "date-time")
        private LocalDateTime createdAt;
    }

    // ══════════════════════════════════════════════════════════
    //  EMPLOYEE
    // ══════════════════════════════════════════════════════════

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "EmployeeRequest", description = "Solicitud de creación o actualización de empleado. Los salarios se manejan en pesos colombianos (COP) con precisión de 15 dígitos y 2 decimales.")
    public static class EmployeeRequest {

        @NotBlank(message = "El tipo de documento es obligatorio")
        @Schema(description = "Tipo de documento de identidad colombiano", example = "CC", maxLength = 5, allowableValues = {"CC", "CE", "TI", "PP", "NIT"}, requiredMode = Schema.RequiredMode.REQUIRED)
        private String documentType;

        @NotBlank(message = "El número de documento es obligatorio")
        @Size(min = 5, max = 20, message = "El documento debe tener entre 5 y 20 caracteres")
        @Pattern(regexp = "^[0-9A-Za-z]+$", message = "El documento solo puede contener letras y números")
        @Schema(description = "Número de documento único del empleado", example = "1234567890", maxLength = 20, requiredMode = Schema.RequiredMode.REQUIRED)
        private String documentNumber;

        @NotBlank(message = "El nombre es obligatorio")
        @Size(min = 2, max = 100, message = "El nombre debe tener entre 2 y 100 caracteres")
        @Schema(description = "Nombre(s) del empleado", example = "Juan Carlos", maxLength = 100, requiredMode = Schema.RequiredMode.REQUIRED)
        private String firstName;

        @NotBlank(message = "El apellido es obligatorio")
        @Size(min = 2, max = 100, message = "El apellido debe tener entre 2 y 100 caracteres")
        @Schema(description = "Apellido(s) del empleado", example = "García López", maxLength = 100, requiredMode = Schema.RequiredMode.REQUIRED)
        private String lastName;

        @NotBlank @Email(message = "El email debe ser válido")
        @Size(max = 150, message = "El email no puede exceder 150 caracteres")
        @Schema(description = "Correo electrónico del empleado", example = "jgarcia@empresa.com", maxLength = 150, format = "email", requiredMode = Schema.RequiredMode.REQUIRED)
        private String email;

        @Size(max = 20, message = "El teléfono no puede exceder 20 caracteres")
        @Schema(description = "Teléfono del empleado", example = "+57 310 123 4567", maxLength = 20)
        private String phone;

        @NotBlank(message = "El cargo es obligatorio")
        @Size(min = 2, max = 150, message = "El cargo debe tener entre 2 y 150 caracteres")
        @Schema(description = "Cargo o posición del empleado", example = "Desarrollador Senior", maxLength = 150, requiredMode = Schema.RequiredMode.REQUIRED)
        private String position;

        @Size(max = 100, message = "El departamento no puede exceder 100 caracteres")
        @Schema(description = "Departamento o área de la empresa", example = "Tecnología", maxLength = 100)
        private String department;

        @NotNull(message = "El salario base es obligatorio")
        @DecimalMin(value = "0.00", message = "El salario debe ser positivo")
        @Digits(integer = 13, fraction = 2, message = "El salario debe tener máximo 13 dígitos enteros y 2 decimales")
        @Schema(description = "Salario base mensual en COP. Precision: 15 dígitos, 2 decimales. SMMLV 2024: $1,300,000", example = "4500000.00", type = "number", format = "decimal", minimum = "0", requiredMode = Schema.RequiredMode.REQUIRED)
        private BigDecimal baseSalary;

        @NotBlank(message = "El tipo de contrato es obligatorio")
        @Schema(description = "Tipo de contrato laboral colombiano", example = "INDEFINIDO", allowableValues = {"INDEFINIDO", "FIJO", "OBRA_LABOR", "PRESTACION_SERVICIOS"}, requiredMode = Schema.RequiredMode.REQUIRED)
        private String contractType;

        @NotNull(message = "La fecha de ingreso es obligatoria")
        @Schema(description = "Fecha de ingreso del empleado (formato ISO 8601)", example = "2024-01-15", type = "string", format = "date", requiredMode = Schema.RequiredMode.REQUIRED)
        private LocalDate hireDate;

        @Size(max = 100, message = "El banco no puede exceder 100 caracteres")
        @Schema(description = "Nombre del banco para consignación", example = "Bancolombia", maxLength = 100)
        private String bankName;

        @Size(max = 20, message = "El tipo de cuenta no puede exceder 20 caracteres")
        @Schema(description = "Tipo de cuenta bancaria", example = "AHORROS", maxLength = 20, allowableValues = {"AHORROS", "CORRIENTE"})
        private String bankAccountType;

        @Size(max = 30, message = "El número de cuenta no puede exceder 30 caracteres")
        @Pattern(regexp = "^[0-9]*$", message = "El número de cuenta solo puede contener números")
        @Schema(description = "Número de cuenta bancaria", example = "12345678901", maxLength = 30)
        private String bankAccountNumber;

        @NotNull(message = "El ID de empresa es obligatorio")
        @Schema(description = "ID de la empresa a la que pertenece el empleado", example = "1", type = "integer", format = "int64", requiredMode = Schema.RequiredMode.REQUIRED)
        private Long companyId;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "EmployeeResponse", description = "Respuesta con datos de empleado")
    public static class EmployeeResponse {
        @Schema(description = "ID único del empleado", example = "1", type = "integer", format = "int64")
        private Long id;
        @Schema(description = "Tipo de documento", example = "CC", maxLength = 5)
        private String documentType;
        @Schema(description = "Número de documento", example = "1234567890", maxLength = 20)
        private String documentNumber;
        @Schema(description = "Nombre(s)", example = "Juan Carlos", maxLength = 100)
        private String firstName;
        @Schema(description = "Apellido(s)", example = "García López", maxLength = 100)
        private String lastName;
        @Schema(description = "Email", example = "jgarcia@empresa.com", maxLength = 150)
        private String email;
        @Schema(description = "Teléfono", example = "+57 310 123 4567", maxLength = 20)
        private String phone;
        @Schema(description = "Cargo", example = "Desarrollador Senior", maxLength = 150)
        private String position;
        @Schema(description = "Departamento", example = "Tecnología", maxLength = 100)
        private String department;
        @Schema(description = "Salario base mensual (COP)", example = "4500000.00", type = "number", format = "decimal")
        private BigDecimal baseSalary;
        @Schema(description = "Tipo de contrato", example = "INDEFINIDO")
        private String contractType;
        @Schema(description = "Fecha de ingreso", example = "2024-01-15", type = "string", format = "date")
        private LocalDate hireDate;
        @Schema(description = "Fecha de terminación (si aplica)", example = "2025-12-31", type = "string", format = "date")
        private LocalDate endDate;
        @Schema(description = "Banco para consignación", example = "Bancolombia", maxLength = 100)
        private String bankName;
        @Schema(description = "Tipo de cuenta bancaria", example = "AHORROS", maxLength = 20)
        private String bankAccountType;
        @Schema(description = "Número de cuenta bancaria", example = "12345678901", maxLength = 30)
        private String bankAccountNumber;
        @Schema(description = "Estado activo del empleado", example = "true")
        private Boolean isActive;
        @Schema(description = "ID de la empresa", example = "1", type = "integer", format = "int64")
        private Long companyId;
        @Schema(description = "Nombre de la empresa", example = "Empresa ABC S.A.S.")
        private String companyName;
    }

    // ══════════════════════════════════════════════════════════
    //  PLANILLA
    // ══════════════════════════════════════════════════════════

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "PlanillaRequest", description = "Solicitud de creación de planilla de nómina. Los períodos deben ser coherentes (inicio ≤ fin).")
    public static class PlanillaRequest {

        @NotBlank(message = "El tipo de planilla es obligatorio")
        @Schema(description = "Tipo de planilla de nómina colombiana", example = "MENSUAL", allowableValues = {"MENSUAL", "QUINCENAL", "PRIMA", "CESANTIAS", "VACACIONES", "LIQUIDACION"}, requiredMode = Schema.RequiredMode.REQUIRED)
        private String type;

        @NotNull(message = "El ID de empresa es obligatorio")
        @Schema(description = "ID de la empresa para la cual se genera la planilla", example = "1", type = "integer", format = "int64", requiredMode = Schema.RequiredMode.REQUIRED)
        private Long companyId;

        @NotNull(message = "La fecha de inicio del período es obligatoria")
        @Schema(description = "Fecha de inicio del período de la planilla (ISO 8601)", example = "2024-12-01", type = "string", format = "date", requiredMode = Schema.RequiredMode.REQUIRED)
        private LocalDate periodStart;

        @NotNull(message = "La fecha de fin del período es obligatoria")
        @Schema(description = "Fecha de fin del período de la planilla (ISO 8601)", example = "2024-12-31", type = "string", format = "date", requiredMode = Schema.RequiredMode.REQUIRED)
        private LocalDate periodEnd;

        @Schema(description = "Fecha programada de pago (ISO 8601)", example = "2025-01-05", type = "string", format = "date")
        private LocalDate paymentDate;

        @Size(max = 500, message = "Las notas no pueden exceder 500 caracteres")
        @Schema(description = "Notas o comentarios sobre la planilla", example = "Nómina diciembre 2024", maxLength = 500)
        private String notes;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "PlanillaResponse", description = "Respuesta con datos completos de planilla, incluyendo totales calculados y transacciones")
    public static class PlanillaResponse {
        @Schema(description = "ID único de la planilla", example = "1", type = "integer", format = "int64")
        private Long id;
        @Schema(description = "Código único autogenerado", example = "NOM-2024-12-001", maxLength = 30)
        private String code;
        @Schema(description = "Tipo de planilla", example = "MENSUAL")
        private String type;
        @Schema(description = "Estado actual de la planilla", example = "BORRADOR", allowableValues = {"BORRADOR", "EN_REVISION", "APROBADA", "PAGADA", "ANULADA"})
        private String status;
        @Schema(description = "ID de la empresa", example = "1", type = "integer", format = "int64")
        private Long companyId;
        @Schema(description = "Nombre de la empresa", example = "Empresa ABC S.A.S.")
        private String companyName;
        @Schema(description = "Inicio del período", example = "2024-12-01", type = "string", format = "date")
        private LocalDate periodStart;
        @Schema(description = "Fin del período", example = "2024-12-31", type = "string", format = "date")
        private LocalDate periodEnd;
        @Schema(description = "Fecha de pago programada o efectiva", example = "2025-01-05", type = "string", format = "date")
        private LocalDate paymentDate;
        @Schema(description = "Total devengado (salario + auxilio transporte) en COP", example = "45000000.00", type = "number", format = "decimal")
        private BigDecimal totalDevengado;
        @Schema(description = "Total deducciones (salud 4% + pensión 4% empleado) en COP", example = "3600000.00", type = "number", format = "decimal")
        private BigDecimal totalDeducciones;
        @Schema(description = "Total neto a pagar (devengado - deducciones) en COP", example = "41400000.00", type = "number", format = "decimal")
        private BigDecimal totalNeto;
        @Schema(description = "Total aportes patronales (salud 8.5% + pensión 12% + ARL 0.522% + caja 4% + ICBF 3% + SENA 2%) en COP", example = "13509900.00", type = "number", format = "decimal")
        private BigDecimal totalAportes;
        @Schema(description = "Cantidad de empleados incluidos en la planilla", example = "10", type = "integer")
        private Integer employeeCount;
        @Schema(description = "Notas de la planilla", example = "Nómina diciembre 2024", maxLength = 500)
        private String notes;
        @Schema(description = "Usuario que creó la planilla", example = "admin", maxLength = 50)
        private String createdBy;
        @Schema(description = "Usuario que aprobó la planilla", example = "admin", maxLength = 50)
        private String approvedBy;
        @Schema(description = "Fecha de creación", example = "2024-12-01T10:30:00", type = "string", format = "date-time")
        private LocalDateTime createdAt;
        @Schema(description = "Lista de transacciones (movimientos) asociadas a la planilla")
        private List<TransactionResponse> transactions;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "PlanillaStatusRequest", description = "Solicitud de cambio de estado. Flujo: BORRADOR → EN_REVISION → APROBADA → PAGADA. ANULADA permitida desde cualquier estado excepto PAGADA.")
    public static class PlanillaStatusRequest {

        @NotBlank(message = "El nuevo estado es obligatorio")
        @Schema(description = "Nuevo estado de la planilla. Transiciones válidas: BORRADOR→EN_REVISION, EN_REVISION→APROBADA, APROBADA→PAGADA, [cualquiera]→ANULADA",
                example = "EN_REVISION", allowableValues = {"EN_REVISION", "APROBADA", "PAGADA", "ANULADA"}, requiredMode = Schema.RequiredMode.REQUIRED)
        private String newStatus;

        @Size(max = 500, message = "Las notas no pueden exceder 500 caracteres")
        @Schema(description = "Comentario sobre el cambio de estado", example = "Aprobada por gerencia", maxLength = 500)
        private String notes;
    }

    // ══════════════════════════════════════════════════════════
    //  TRANSACTION
    // ══════════════════════════════════════════════════════════

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "TransactionRequest", description = "Solicitud de creación de transacción (movimiento) dentro de una planilla")
    public static class TransactionRequest {

        @NotNull(message = "El ID de planilla es obligatorio")
        @Schema(description = "ID de la planilla a la que pertenece la transacción", example = "1", type = "integer", format = "int64", requiredMode = Schema.RequiredMode.REQUIRED)
        private Long planillaId;

        @NotNull(message = "El ID de empleado es obligatorio")
        @Schema(description = "ID del empleado asociado a la transacción", example = "1", type = "integer", format = "int64", requiredMode = Schema.RequiredMode.REQUIRED)
        private Long employeeId;

        @NotBlank(message = "El tipo de transacción es obligatorio")
        @Schema(description = "Tipo de transacción", example = "DEVENGADO", maxLength = 30, allowableValues = {"DEVENGADO", "DEDUCCION", "APORTE_PATRONAL"}, requiredMode = Schema.RequiredMode.REQUIRED)
        private String type;

        @NotBlank(message = "La categoría es obligatoria")
        @Size(max = 50, message = "La categoría no puede exceder 50 caracteres")
        @Schema(description = "Categoría del concepto", example = "SALARIO", maxLength = 50, allowableValues = {"SALARIO", "AUXILIO_TRANSPORTE", "SALUD_EMPLEADO", "PENSION_EMPLEADO", "SALUD_PATRONAL", "PENSION_PATRONAL", "ARL", "CAJA", "ICBF", "SENA"}, requiredMode = Schema.RequiredMode.REQUIRED)
        private String category;

        @NotBlank(message = "El concepto es obligatorio")
        @Size(max = 200, message = "El concepto no puede exceder 200 caracteres")
        @Schema(description = "Descripción del concepto de la transacción", example = "Salario base mensual", maxLength = 200, requiredMode = Schema.RequiredMode.REQUIRED)
        private String concept;

        @NotNull(message = "El monto es obligatorio")
        @DecimalMin(value = "0.01", message = "El monto debe ser mayor a 0")
        @Digits(integer = 13, fraction = 2, message = "El monto debe tener máximo 13 dígitos enteros y 2 decimales")
        @Schema(description = "Monto de la transacción en COP (precision: 15 dígitos, 2 decimales)", example = "4500000.00", type = "number", format = "decimal", minimum = "0.01", requiredMode = Schema.RequiredMode.REQUIRED)
        private BigDecimal amount;

        @Schema(description = "Indica si la transacción es una deducción (true) o un devengado (false)", example = "false", type = "boolean")
        private Boolean isDeduction;

        @Size(max = 500, message = "Las notas no pueden exceder 500 caracteres")
        @Schema(description = "Notas o comentarios", example = "Pago salario dic 2024", maxLength = 500)
        private String notes;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "TransactionResponse", description = "Respuesta con datos de transacción/movimiento de nómina")
    public static class TransactionResponse {
        @Schema(description = "ID único de la transacción", example = "1", type = "integer", format = "int64")
        private Long id;
        @Schema(description = "ID de la planilla", example = "1", type = "integer", format = "int64")
        private Long planillaId;
        @Schema(description = "ID del empleado", example = "1", type = "integer", format = "int64")
        private Long employeeId;
        @Schema(description = "Nombre completo del empleado", example = "Juan Carlos García López", maxLength = 200)
        private String employeeName;
        @Schema(description = "Tipo de transacción", example = "DEVENGADO", maxLength = 30)
        private String type;
        @Schema(description = "Categoría", example = "SALARIO", maxLength = 50)
        private String category;
        @Schema(description = "Concepto", example = "Salario base mensual", maxLength = 200)
        private String concept;
        @Schema(description = "Monto en COP", example = "4500000.00", type = "number", format = "decimal")
        private BigDecimal amount;
        @Schema(description = "Es deducción", example = "false")
        private Boolean isDeduction;
        @Schema(description = "Referencia de la transacción", example = "TRX-2024-001", maxLength = 50)
        private String reference;
        @Schema(description = "Estado de la transacción", example = "PROCESADA", maxLength = 20)
        private String status;
        @Schema(description = "Notas", maxLength = 500)
        private String notes;
        @Schema(description = "Fecha de creación", type = "string", format = "date-time")
        private LocalDateTime createdAt;
    }

    // ══════════════════════════════════════════════════════════
    //  PAYROLL GENERATION
    // ══════════════════════════════════════════════════════════

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "GeneratePayrollRequest", description = "Solicitud de generación automática de nómina. Calcula salarios, deducciones y aportes patronales según normativa colombiana.")
    public static class GeneratePayrollRequest {

        @NotNull(message = "El ID de planilla es obligatorio")
        @Schema(description = "ID de la planilla sobre la cual se generará la nómina", example = "1", type = "integer", format = "int64", requiredMode = Schema.RequiredMode.REQUIRED)
        private Long planillaId;

        @Schema(description = "Lista de IDs de empleados a incluir. Si está vacía o null, se incluyen TODOS los empleados activos de la empresa", example = "[1, 2, 3]", type = "array")
        private List<Long> employeeIds;

        @Schema(description = "Si es true, incluye auxilio de transporte ($162,000 COP/2024) para empleados que ganen hasta 2 SMMLV ($2,600,000 COP)", example = "true", type = "boolean")
        private Boolean includeTransportAllowance;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "PayrollSummary", description = "Resumen de nómina generada con totales y detalle por empleado")
    public static class PayrollSummary {
        @Schema(description = "ID de la planilla", example = "1")
        private Long planillaId;
        @Schema(description = "Código de la planilla", example = "NOM-2024-12-001", maxLength = 30)
        private String planillaCode;
        @Schema(description = "Cantidad de empleados procesados", example = "10", type = "integer")
        private Integer employeesProcessed;
        @Schema(description = "Total devengado de la nómina (COP)", example = "45000000.00", type = "number")
        private BigDecimal totalDevengado;
        @Schema(description = "Total deducciones de empleados (COP)", example = "3600000.00", type = "number")
        private BigDecimal totalDeducciones;
        @Schema(description = "Total neto a pagar a empleados (COP)", example = "41400000.00", type = "number")
        private BigDecimal totalNeto;
        @Schema(description = "Total aportes patronales (COP)", example = "13509900.00", type = "number")
        private BigDecimal totalAportesPatronales;
        @Schema(description = "Detalle de liquidación por cada empleado")
        private List<EmployeePayrollDetail> details;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "EmployeePayrollDetail", description = "Detalle de liquidación individual de un empleado según normativa laboral colombiana")
    public static class EmployeePayrollDetail {
        @Schema(description = "ID del empleado", example = "1")
        private Long employeeId;
        @Schema(description = "Nombre completo", example = "Juan Carlos García López")
        private String employeeName;
        @Schema(description = "Salario base mensual (COP)", example = "4500000.00")
        private BigDecimal salarioBase;
        @Schema(description = "Auxilio de transporte ($162,000 si salario ≤ 2 SMMLV)", example = "0.00")
        private BigDecimal auxilioTransporte;
        @Schema(description = "Total devengado = salario + auxilio", example = "4500000.00")
        private BigDecimal totalDevengado;
        @Schema(description = "Deducción salud empleado (4% del salario base)", example = "180000.00")
        private BigDecimal saludEmpleado;
        @Schema(description = "Deducción pensión empleado (4% del salario base)", example = "180000.00")
        private BigDecimal pensionEmpleado;
        @Schema(description = "Total deducciones = salud + pensión empleado", example = "360000.00")
        private BigDecimal totalDeducciones;
        @Schema(description = "Neto a pagar = devengado - deducciones", example = "4140000.00")
        private BigDecimal netoAPagar;
        @Schema(description = "Aporte patronal salud (8.5% del salario base)", example = "382500.00")
        private BigDecimal saludPatronal;
        @Schema(description = "Aporte patronal pensión (12% del salario base)", example = "540000.00")
        private BigDecimal pensionPatronal;
        @Schema(description = "Aporte ARL riesgo I (0.522% del salario base)", example = "23490.00")
        private BigDecimal arlPatronal;
        @Schema(description = "Aporte Caja de Compensación (4% del salario base)", example = "180000.00")
        private BigDecimal cajaPatronal;
        @Schema(description = "Aporte ICBF (3% del salario base)", example = "135000.00")
        private BigDecimal icbfPatronal;
        @Schema(description = "Aporte SENA (2% del salario base)", example = "90000.00")
        private BigDecimal senaPatronal;
        @Schema(description = "Total aportes patronales", example = "1350990.00")
        private BigDecimal totalAportesPatronales;
    }

    // ══════════════════════════════════════════════════════════
    //  PAYMENT GATEWAY (PASARELA DE PAGOS SIMULADA)
    // ══════════════════════════════════════════════════════════

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "PaymentInitRequest", description = "Solicitud para iniciar un pago de planilla a través de la pasarela simulada")
    public static class PaymentInitRequest {

        @NotNull(message = "El ID de planilla es obligatorio")
        @Schema(description = "ID de la planilla a pagar (debe estar en estado APROBADA)", example = "1", type = "integer", format = "int64", requiredMode = Schema.RequiredMode.REQUIRED)
        private Long planillaId;

        @NotBlank(message = "El método de pago es obligatorio")
        @Size(max = 30, message = "El método de pago no puede exceder 30 caracteres")
        @Schema(description = "Método de pago seleccionado. Puede ser 'PENDING' si se seleccionará en la pasarela, o un método específico.", example = "CREDIT_CARD", maxLength = 30,
                allowableValues = {"CREDIT_CARD", "DEBIT_CARD", "PSE", "BANK_TRANSFER", "NEQUI", "DAVIPLATA", "PENDING"}, requiredMode = Schema.RequiredMode.REQUIRED)
        private String paymentMethod;

        @Schema(description = "URL de retorno después del pago (para redirección frontend)", example = "http://localhost:4200/planillas", maxLength = 500)
        private String returnUrl;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "PaymentInitResponse", description = "Respuesta con la sesión de pago creada. El frontend redirige al usuario a la URL de la pasarela.")
    public static class PaymentInitResponse {
        @Schema(description = "ID único de la sesión de pago", example = "PAY-20241201-ABC123", maxLength = 50)
        private String paymentSessionId;
        @Schema(description = "URL de la pasarela de pagos simulada", example = "http://localhost:4200/payment-gateway/PAY-20241201-ABC123")
        private String gatewayUrl;
        @Schema(description = "Monto total a pagar en COP", example = "41400000.00", type = "number", format = "decimal")
        private BigDecimal amount;
        @Schema(description = "Moneda", example = "COP", maxLength = 3)
        private String currency;
        @Schema(description = "Estado de la sesión de pago", example = "PENDING", allowableValues = {"PENDING", "PROCESSING", "COMPLETED", "FAILED", "EXPIRED"})
        private String status;
        @Schema(description = "Fecha de expiración de la sesión (15 minutos)", type = "string", format = "date-time")
        private LocalDateTime expiresAt;
        @Schema(description = "Referencia de la planilla", example = "NOM-2024-12-001")
        private String planillaCode;
        @Schema(description = "Nombre de la empresa", example = "Empresa ABC S.A.S.")
        private String companyName;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "PaymentConfirmRequest", description = "Solicitud de confirmación de pago. Para tarjetas: enviar cardHolderName y cardNumber. Para wallets (NEQUI/DAVIPLATA): enviar phoneNumber (el OTP debe haber sido verificado previamente via /otp/verify).")
    public static class PaymentConfirmRequest {

        @NotBlank(message = "El ID de sesión es obligatorio")
        @Schema(description = "ID de la sesión de pago", example = "PAY-20241201-ABC123", maxLength = 50, requiredMode = Schema.RequiredMode.REQUIRED)
        private String paymentSessionId;

        @Size(max = 100, message = "El nombre del titular no puede exceder 100 caracteres")
        @Schema(description = "Nombre del titular de la tarjeta/cuenta. Requerido para CREDIT_CARD y DEBIT_CARD.", example = "Juan Carlos García", maxLength = 100)
        private String cardHolderName;

        @Size(max = 19, message = "El número de tarjeta no puede exceder 19 caracteres")
        @Schema(description = "Número de tarjeta (simulado, solo últimos 4 dígitos se almacenan). Requerido para CREDIT_CARD y DEBIT_CARD. Tarjeta de prueba: 4111111111111111. Tarjeta rechazada: 4000000000000002.", example = "4111111111111111", maxLength = 19)
        private String cardNumber;

        @Schema(description = "Código de autorización simulado por la pasarela", example = "AUTH-789456", maxLength = 30)
        private String authorizationCode;

        @Size(max = 20, message = "El teléfono no puede exceder 20 caracteres")
        @Schema(description = "Número de teléfono asociado a la billetera digital. Requerido para NEQUI y DAVIPLATA.", example = "3101234567", maxLength = 20)
        private String phoneNumber;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "PaymentConfirmResponse", description = "Respuesta de confirmación de pago. Si el pago es exitoso, la planilla cambia automáticamente a estado PAGADA.")
    public static class PaymentConfirmResponse {
        @Schema(description = "ID de la sesión de pago", example = "PAY-20241201-ABC123")
        private String paymentSessionId;
        @Schema(description = "ID del registro de pago", example = "1", type = "integer", format = "int64")
        private Long paymentId;
        @Schema(description = "Estado resultante del pago", example = "COMPLETED", allowableValues = {"COMPLETED", "FAILED", "EXPIRED"})
        private String status;
        @Schema(description = "Código de autorización", example = "AUTH-789456", maxLength = 30)
        private String authorizationCode;
        @Schema(description = "Referencia de transacción bancaria simulada", example = "TXN-20241201-123456", maxLength = 50)
        private String transactionReference;
        @Schema(description = "Monto pagado en COP", example = "41400000.00", type = "number", format = "decimal")
        private BigDecimal amountPaid;
        @Schema(description = "Fecha del pago", type = "string", format = "date-time")
        private LocalDateTime paidAt;
        @Schema(description = "ID de la planilla pagada", example = "1")
        private Long planillaId;
        @Schema(description = "Nuevo estado de la planilla (PAGADA si éxito)", example = "PAGADA")
        private String planillaStatus;
        @Schema(description = "Mensaje de resultado", example = "Pago procesado exitosamente. Planilla marcada como PAGADA.")
        private String message;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "PaymentStatusResponse", description = "Estado actual de una sesión de pago")
    public static class PaymentStatusResponse {
        @Schema(description = "ID de la sesión de pago")
        private String paymentSessionId;
        @Schema(description = "Estado del pago", allowableValues = {"PENDING", "PROCESSING", "COMPLETED", "FAILED", "EXPIRED"})
        private String status;
        @Schema(description = "Monto", type = "number", format = "decimal")
        private BigDecimal amount;
        @Schema(description = "Método de pago utilizado")
        private String paymentMethod;
        @Schema(description = "Referencia de la planilla")
        private String planillaCode;
        @Schema(description = "Fecha de creación", type = "string", format = "date-time")
        private LocalDateTime createdAt;
        @Schema(description = "Fecha del pago (si completado)", type = "string", format = "date-time")
        private LocalDateTime paidAt;
        @Schema(description = "Referencia de transacción bancaria")
        private String transactionReference;
    }

    // ══════════════════════════════════════════════════════════
    //  OTP (VERIFICACIÓN BILLETERAS DIGITALES)
    // ══════════════════════════════════════════════════════════

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "OtpSendRequest", description = "Solicitud de envío de OTP para pagos por billetera digital (Nequi/Daviplata). Se debe solicitar el OTP ANTES de confirmar el pago.")
    public static class OtpSendRequest {

        @NotBlank(message = "El ID de sesión de pago es obligatorio")
        @Schema(description = "ID de la sesión de pago activa", example = "PAY-20241201-ABC123", maxLength = 50, requiredMode = Schema.RequiredMode.REQUIRED)
        private String paymentSessionId;

        @NotBlank(message = "El número de teléfono es obligatorio")
        @Size(min = 7, max = 20, message = "El teléfono debe tener entre 7 y 20 caracteres")
        @Schema(description = "Número de teléfono colombiano registrado en la billetera digital", example = "3101234567", maxLength = 20, requiredMode = Schema.RequiredMode.REQUIRED)
        private String phoneNumber;

        @NotBlank(message = "El tipo de billetera es obligatorio")
        @Schema(description = "Tipo de billetera digital", example = "NEQUI", allowableValues = {"NEQUI", "DAVIPLATA"}, requiredMode = Schema.RequiredMode.REQUIRED)
        private String walletType;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "OtpSendResponse", description = "Respuesta del envío de OTP. En modo pruebas, el código OTP se incluye directamente en la respuesta.")
    public static class OtpSendResponse {
        @Schema(description = "Mensaje confirmando el envío", example = "Código OTP enviado a ***1234567 vía NEQUI")
        private String message;
        @Schema(description = "Teléfono enmascarado por seguridad", example = "***1234567")
        private String maskedPhone;
        @Schema(description = "Tiempo de expiración del OTP en segundos", example = "300", type = "integer")
        private Integer expiresInSeconds;
        @Schema(description = "Tipo de billetera", example = "NEQUI", allowableValues = {"NEQUI", "DAVIPLATA"})
        private String walletType;
        @Schema(description = "ID de la sesión de pago", example = "PAY-20241201-ABC123")
        private String paymentSessionId;
        @Schema(description = "Código OTP generado (solo en modo pruebas/desarrollo)", example = "482916")
        private String otpCode;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "OtpVerifyRequest", description = "Solicitud de verificación del código OTP. El usuario tiene 3 intentos y 5 minutos antes de que expire.")
    public static class OtpVerifyRequest {

        @NotBlank(message = "El ID de sesión de pago es obligatorio")
        @Schema(description = "ID de la sesión de pago", example = "PAY-20241201-ABC123", maxLength = 50, requiredMode = Schema.RequiredMode.REQUIRED)
        private String paymentSessionId;

        @NotBlank(message = "El código OTP es obligatorio")
        @Size(min = 6, max = 6, message = "El código OTP debe tener exactamente 6 dígitos")
        @Schema(description = "Código OTP de 6 dígitos recibido en el teléfono", example = "123456", minLength = 6, maxLength = 6, requiredMode = Schema.RequiredMode.REQUIRED)
        private String otpCode;

        @NotBlank(message = "El tipo de billetera es obligatorio")
        @Schema(description = "Tipo de billetera digital", example = "NEQUI", allowableValues = {"NEQUI", "DAVIPLATA"}, requiredMode = Schema.RequiredMode.REQUIRED)
        private String walletType;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "OtpVerifyResponse", description = "Resultado de la verificación del OTP")
    public static class OtpVerifyResponse {
        @Schema(description = "Indica si el OTP fue verificado correctamente", example = "true")
        private Boolean verified;
        @Schema(description = "Mensaje descriptivo del resultado", example = "Código OTP verificado correctamente. Puede confirmar el pago.")
        private String message;
        @Schema(description = "ID de la sesión de pago", example = "PAY-20241201-ABC123")
        private String paymentSessionId;
    }

    // ══════════════════════════════════════════════════════════
    //  PAGINATION
    // ══════════════════════════════════════════════════════════

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "PageResponse", description = "Respuesta paginada genérica. Contiene una página de resultados con metadatos de paginación.")
    public static class PageResponse<T> {
        @Schema(description = "Lista de elementos en la página actual")
        private List<T> content;
        @Schema(description = "Número de página actual (base 0)", example = "0", type = "integer")
        private int page;
        @Schema(description = "Tamaño de página solicitado", example = "10", type = "integer")
        private int size;
        @Schema(description = "Total de elementos en todas las páginas", example = "150", type = "integer", format = "int64")
        private long totalElements;
        @Schema(description = "Total de páginas disponibles", example = "15", type = "integer")
        private int totalPages;
        @Schema(description = "Es la primera página", example = "true")
        private boolean first;
        @Schema(description = "Es la última página", example = "false")
        private boolean last;
    }

    // ══════════════════════════════════════════════════════════
    //  AUDIT
    // ══════════════════════════════════════════════════════════

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    @Schema(name = "AuditLogResponse", description = "Registro de auditoría del sistema. Registra cada acción realizada en la API.")
    public static class AuditLogResponse {
        @Schema(description = "ID del registro de auditoría", example = "1", type = "integer", format = "int64")
        private Long id;
        @Schema(description = "ID del usuario que realizó la acción", example = "1", type = "integer", format = "int64")
        private Long userId;
        @Schema(description = "Nombre de usuario", example = "admin", maxLength = 50)
        private String username;
        @Schema(description = "Acción realizada", example = "CREATE_COMPANY", maxLength = 100)
        private String action;
        @Schema(description = "Tipo de recurso afectado", example = "Company", maxLength = 50)
        private String resource;
        @Schema(description = "ID del recurso afectado", example = "1", maxLength = 50)
        private String resourceId;
        @Schema(description = "Detalles adicionales de la acción", maxLength = 1000)
        private String details;
        @Schema(description = "Dirección IP del cliente", example = "192.168.1.100", maxLength = 45)
        private String ipAddress;
        @Schema(description = "Método de autenticación utilizado", example = "JWT", maxLength = 20, allowableValues = {"BASIC", "API_KEY", "JWT", "OAUTH2", "SESSION"})
        private String authMethod;
        @Schema(description = "Fecha y hora del evento", type = "string", format = "date-time")
        private LocalDateTime createdAt;
    }
}