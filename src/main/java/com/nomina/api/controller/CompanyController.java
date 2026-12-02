package com.nomina.api.controller;

import com.nomina.api.exception.GlobalExceptionHandler.ErrorResponse;
import com.nomina.api.model.dto.BusinessDtos.*;
import com.nomina.api.service.CompanyService;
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
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/companies")
@RequiredArgsConstructor
@Tag(name = "Empresas", description = "Gestión completa de empresas (CRUD). Requiere autenticación con cualquiera de los 5 métodos soportados. Roles: lectura=todos, escritura=ADMIN/CONTADOR, eliminación=ADMIN.")
@SecurityRequirement(name = "bearerAuth")
@SecurityRequirement(name = "apiKeyAuth")
@SecurityRequirement(name = "sessionAuth")
@SecurityRequirement(name = "basicAuth")
public class CompanyController {

    private final CompanyService companyService;

    @GetMapping
    @Operation(summary = "Listar empresas con paginación",
            description = "Retorna todas las empresas activas paginadas. Accesible por todos los roles autenticados.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de empresas obtenida exitosamente",
                    content = @Content(schema = @Schema(implementation = Page.class))),
            @ApiResponse(responseCode = "401", description = "No autenticado — token, API Key, sesión o credenciales faltantes/inválidos",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Método de autenticación no permitido para el rol del usuario",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<Page<CompanyResponse>> findAll(
            @Parameter(description = "Número de página (base 0)", example = "0", schema = @Schema(type = "integer", minimum = "0", defaultValue = "0"))
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Tamaño de página (1-100)", example = "10", schema = @Schema(type = "integer", minimum = "1", maximum = "100", defaultValue = "10"))
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(companyService.findAll(PageRequest.of(page, size)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener empresa por ID",
            description = "Retorna los datos de una empresa específica. Accesible por todos los roles autenticados.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Empresa encontrada",
                    content = @Content(schema = @Schema(implementation = CompanyResponse.class))),
            @ApiResponse(responseCode = "401", description = "No autenticado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Empresa no encontrada con el ID proporcionado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<CompanyResponse> findById(
            @Parameter(description = "ID único de la empresa", required = true, example = "1",
                    schema = @Schema(type = "integer", format = "int64", minimum = "1"))
            @PathVariable Long id) {
        return ResponseEntity.ok(companyService.findById(id));
    }

    @PostMapping
    @Operation(summary = "Crear empresa",
            description = "Crea una nueva empresa en el sistema. El NIT debe ser único. Solo roles ADMIN y CONTADOR.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Empresa creada exitosamente",
                    content = @Content(schema = @Schema(implementation = CompanyResponse.class))),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos (validación fallida)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "No autenticado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Sin permisos — requiere rol ADMIN o CONTADOR",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "NIT ya existe en el sistema",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PreAuthorize("hasAnyRole('ADMIN','CONTADOR')")
    public ResponseEntity<CompanyResponse> create(
            @Parameter(description = "Datos de la empresa a crear", required = true)
            @Valid @RequestBody CompanyRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(companyService.create(req));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar empresa",
            description = "Actualiza todos los datos de una empresa existente. El NIT no puede duplicarse. Solo roles ADMIN y CONTADOR.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Empresa actualizada exitosamente",
                    content = @Content(schema = @Schema(implementation = CompanyResponse.class))),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "No autenticado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Sin permisos — requiere rol ADMIN o CONTADOR",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Empresa no encontrada",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "NIT ya existe en otra empresa",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PreAuthorize("hasAnyRole('ADMIN','CONTADOR')")
    public ResponseEntity<CompanyResponse> update(
            @Parameter(description = "ID de la empresa a actualizar", required = true, example = "1",
                    schema = @Schema(type = "integer", format = "int64", minimum = "1"))
            @PathVariable Long id,
            @Parameter(description = "Nuevos datos de la empresa", required = true)
            @Valid @RequestBody CompanyRequest req) {
        return ResponseEntity.ok(companyService.update(id, req));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar empresa (soft delete)",
            description = "Desactiva una empresa (soft delete). No se elimina de la base de datos. Solo rol ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Empresa eliminada exitosamente"),
            @ApiResponse(responseCode = "401", description = "No autenticado",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Sin permisos — requiere rol ADMIN",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Empresa no encontrada",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(
            @Parameter(description = "ID de la empresa a eliminar", required = true, example = "1",
                    schema = @Schema(type = "integer", format = "int64", minimum = "1"))
            @PathVariable Long id) {
        companyService.delete(id);
        return ResponseEntity.noContent().build();
    }
}