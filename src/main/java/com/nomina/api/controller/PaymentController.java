package com.nomina.api.controller;

import com.nomina.api.exception.GlobalExceptionHandler.ErrorResponse;
import com.nomina.api.model.dto.BusinessDtos.*;
import com.nomina.api.service.OtpService;
import com.nomina.api.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Tag(name = "Pasarela de Pagos", description = """
        Pasarela de pagos simulada para planillas de nómina colombiana.

        **Flujo para tarjetas (CREDIT_CARD, DEBIT_CARD):**
        1. POST /initiate → Crear sesión de pago
        2. POST /confirm → Confirmar con datos de tarjeta

        **Flujo para billeteras digitales (NEQUI, DAVIPLATA):**
        1. POST /initiate → Crear sesión de pago
        2. POST /otp/send → Enviar código OTP al teléfono
        3. POST /otp/verify → Verificar código OTP
        4. POST /confirm → Confirmar pago (OTP debe estar verificado)

        **Flujo PSE:**
        1. POST /initiate → Crear sesión de pago
        2. POST /confirm → Confirmar (simulación de redirección bancaria)

        **Tarjetas de prueba:** 4111111111111111 (éxito), 4000000000000002 (rechazo).
        La sesión de pago expira en 15 minutos.
        """)
@SecurityRequirement(name = "bearerAuth")
@SecurityRequirement(name = "apiKeyAuth")
@SecurityRequirement(name = "sessionAuth")
@SecurityRequirement(name = "basicAuth")
public class PaymentController {

    private final PaymentService paymentService;
    private final OtpService otpService;

    // ──────────────────────────────────────────────────────────
    //  PAYMENT FLOW
    // ──────────────────────────────────────────────────────────

    @PostMapping("/initiate")
    @Operation(summary = "Iniciar pago de planilla",
            description = """
                    Crea una sesión de pago para una planilla en estado APROBADA.
                    Retorna un ID de sesión y una URL de pasarela simulada.
                    La sesión expira en 15 minutos.

                    **Medios de pago disponibles:** CREDIT_CARD, DEBIT_CARD, PSE, BANK_TRANSFER, NEQUI, DAVIPLATA.

                    **Requisitos:**
                    - La planilla debe estar en estado APROBADA
                    - No debe existir otro pago pendiente para la misma planilla
                    - Requiere rol ADMIN o CONTADOR
                    """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sesión de pago creada exitosamente",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = PaymentInitResponse.class))),
            @ApiResponse(responseCode = "400", description = "Error de negocio: planilla no está APROBADA o ya tiene pago pendiente",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {"status": 400, "error": "Bad Request", "message": "Solo se pueden pagar planillas en estado APROBADA. Estado actual: BORRADOR", "path": "/api/payments/initiate", "timestamp": "2024-12-01T10:30:00"}
                                    """))),
            @ApiResponse(responseCode = "401", description = "No autenticado — token JWT, API key, sesión o credenciales faltantes/inválidas",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Sin permisos — requiere rol ADMIN o CONTADOR",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Planilla no encontrada con el ID proporcionado",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PreAuthorize("hasAnyRole('ADMIN','CONTADOR')")
    public ResponseEntity<PaymentInitResponse> initiatePayment(
            @Parameter(description = "Datos para iniciar el pago", required = true)
            @Valid @RequestBody PaymentInitRequest request,
            Authentication auth) {
        return ResponseEntity.ok(paymentService.initiatePayment(request, auth.getName()));
    }

    @PostMapping("/confirm")
    @Operation(summary = "Confirmar y procesar pago",
            description = """
                    Procesa el pago en la pasarela simulada.

                    **Para tarjetas:** Enviar cardHolderName y cardNumber.
                    - Tarjeta exitosa: 4111111111111111
                    - Tarjeta rechazada: 4000000000000002

                    **Para billeteras (NEQUI/DAVIPLATA):** Enviar phoneNumber.
                    - El OTP debe haber sido verificado previamente via POST /otp/verify
                    - Si no se verificó el OTP, el pago será rechazado

                    **Para PSE:** Enviar cardHolderName (nombre del titular de la cuenta bancaria).

                    Si el pago es exitoso, la planilla cambia automáticamente a estado PAGADA.
                    """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pago procesado — ver campo 'status' para el resultado: COMPLETED (exitoso), FAILED (rechazado) o EXPIRED (sesión expirada)",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = PaymentConfirmResponse.class))),
            @ApiResponse(responseCode = "400", description = "Error de validación o pago no está en estado válido para confirmar",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {"status": 400, "error": "Bad Request", "message": "Debe verificar el OTP antes de confirmar el pago por NEQUI", "path": "/api/payments/confirm", "timestamp": "2024-12-01T10:30:00"}
                                    """))),
            @ApiResponse(responseCode = "401", description = "No autenticado",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Sin permisos — requiere rol ADMIN o CONTADOR",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Sesión de pago no encontrada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PreAuthorize("hasAnyRole('ADMIN','CONTADOR')")
    public ResponseEntity<PaymentConfirmResponse> confirmPayment(
            @Parameter(description = "Datos de confirmación del pago", required = true)
            @Valid @RequestBody PaymentConfirmRequest request) {
        return ResponseEntity.ok(paymentService.confirmPayment(request));
    }

    @GetMapping("/{sessionId}/status")
    @Operation(summary = "Consultar estado del pago",
            description = """
                    Retorna el estado actual de una sesión de pago.

                    **Estados posibles:**
                    - `PENDING` — Esperando confirmación del usuario
                    - `PROCESSING` — En proceso de verificación
                    - `COMPLETED` — Pago exitoso, planilla marcada como PAGADA
                    - `FAILED` — Pago rechazado por la pasarela
                    - `EXPIRED` — Sesión expirada (más de 15 minutos)
                    """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado del pago obtenido exitosamente",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = PaymentStatusResponse.class))),
            @ApiResponse(responseCode = "401", description = "No autenticado",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Sesión de pago no encontrada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<PaymentStatusResponse> getPaymentStatus(
            @Parameter(description = "ID de la sesión de pago", required = true, example = "PAY-20241201-ABC12345",
                    schema = @Schema(type = "string", maxLength = 50))
            @PathVariable String sessionId) {
        return ResponseEntity.ok(paymentService.getPaymentStatus(sessionId));
    }

    // ──────────────────────────────────────────────────────────
    //  UPDATE PAYMENT METHOD
    // ──────────────────────────────────────────────────────────

    @PatchMapping("/{sessionId}/method")
    @Operation(summary = "Actualizar método de pago de una sesión",
            description = """
                    Actualiza el método de pago de una sesión existente en estado PENDING.
                    Se usa cuando el método se selecciona dentro de la pasarela de pagos,
                    después de haber creado la sesión.

                    **Métodos válidos:** CREDIT_CARD, DEBIT_CARD, PSE, BANK_TRANSFER, NEQUI, DAVIPLATA
                    """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Método de pago actualizado",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = PaymentStatusResponse.class))),
            @ApiResponse(responseCode = "400", description = "Sesión no está en estado PENDING o método inválido",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "No autenticado",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Sesión de pago no encontrada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PreAuthorize("hasAnyRole('ADMIN','CONTADOR')")
    public ResponseEntity<PaymentStatusResponse> updatePaymentMethod(
            @Parameter(description = "ID de la sesión de pago", required = true, example = "PAY-20241201-ABC12345")
            @PathVariable String sessionId,
            @Parameter(description = "Nuevo método de pago", required = true,
                    schema = @Schema(type = "string", allowableValues = {"CREDIT_CARD", "DEBIT_CARD", "PSE", "BANK_TRANSFER", "NEQUI", "DAVIPLATA"}))
            @RequestParam String paymentMethod) {
        return ResponseEntity.ok(paymentService.updatePaymentMethod(sessionId, paymentMethod));
    }

    // ──────────────────────────────────────────────────────────
    //  OTP (BILLETERAS DIGITALES)
    // ──────────────────────────────────────────────────────────

    @PostMapping("/otp/send")
    @Operation(summary = "Enviar código OTP para billetera digital",
            description = """
                    Genera y envía un código OTP de 6 dígitos al teléfono registrado en la billetera digital (Nequi o Daviplata).

                    **En desarrollo:** El código OTP se imprime en los logs del servidor (consola).
                    **En producción:** Se enviaría por SMS al teléfono indicado.

                    **Validaciones:**
                    - La sesión de pago debe existir y estar en estado PENDING
                    - El método de pago debe ser NEQUI o DAVIPLATA
                    - El tipo de billetera debe coincidir con el método de pago registrado

                    **Configuración OTP:**
                    - Duración: 5 minutos
                    - Máximo 3 intentos de verificación
                    - Código de 6 dígitos numéricos
                    """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "OTP enviado exitosamente al teléfono",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = OtpSendResponse.class))),
            @ApiResponse(responseCode = "400", description = "Error de validación o método de pago no es billetera digital",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {"status": 400, "error": "Bad Request", "message": "OTP solo es requerido para pagos por NEQUI o DAVIPLATA. Método actual: CREDIT_CARD", "path": "/api/payments/otp/send", "timestamp": "2024-12-01T10:30:00"}
                                    """))),
            @ApiResponse(responseCode = "401", description = "No autenticado",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Sin permisos — requiere rol ADMIN o CONTADOR",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Sesión de pago no encontrada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PreAuthorize("hasAnyRole('ADMIN','CONTADOR')")
    public ResponseEntity<OtpSendResponse> sendOtp(
            @Parameter(description = "Datos para envío del OTP", required = true)
            @Valid @RequestBody OtpSendRequest request) {
        return ResponseEntity.ok(otpService.sendOtp(request));
    }

    @PostMapping("/otp/verify")
    @Operation(summary = "Verificar código OTP",
            description = """
                    Verifica el código OTP ingresado por el usuario.

                    **Reglas:**
                    - El código debe coincidir exactamente (6 dígitos)
                    - Máximo 3 intentos por código generado
                    - El código expira a los 5 minutos
                    - Si se agotan los intentos o expira, solicitar nuevo OTP con POST /otp/send
                    - Una vez verificado, puede proceder a confirmar el pago con POST /confirm
                    """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Resultado de la verificación — ver campo 'verified' (true=éxito, false=código incorrecto/expirado)",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = OtpVerifyResponse.class))),
            @ApiResponse(responseCode = "400", description = "Error de validación en los campos de entrada",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {"status": 400, "error": "Validation Error", "message": "Errores de validación en la solicitud", "validationErrors": {"otpCode": "El código OTP debe tener exactamente 6 dígitos"}, "path": "/api/payments/otp/verify", "timestamp": "2024-12-01T10:30:00"}
                                    """))),
            @ApiResponse(responseCode = "401", description = "No autenticado",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Sin permisos — requiere rol ADMIN o CONTADOR",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PreAuthorize("hasAnyRole('ADMIN','CONTADOR')")
    public ResponseEntity<OtpVerifyResponse> verifyOtp(
            @Parameter(description = "Datos de verificación del OTP", required = true)
            @Valid @RequestBody OtpVerifyRequest request) {
        return ResponseEntity.ok(otpService.verifyOtp(request));
    }
}