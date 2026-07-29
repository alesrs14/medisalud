package com.medisalud.agendamiento.controller;

import com.medisalud.agendamiento.dto.request.CitaRequest;
import com.medisalud.agendamiento.dto.request.ReprogramacionRequest;
import com.medisalud.agendamiento.dto.response.CitaResponse;
import com.medisalud.agendamiento.entity.EstadoCita;
import com.medisalud.agendamiento.exception.ErrorResponse;
import com.medisalud.agendamiento.service.CitaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/citas")
@RequiredArgsConstructor
@Tag(name = "Citas", description = "Reserva, consulta, cancelación y reprogramación de citas "
        + "(RF-03, RF-05, RF-06, RN-06)")
public class CitaController {

    private final CitaService citaService;

    @Operation(summary = "Reservar una cita",
            description = "RF-03: reserva una cita en estado PROGRAMADA. Valida horario de atención "
                    + "(RN-01), disponibilidad del médico (RN-02), fecha de nacimiento del paciente "
                    + "(RN-03), disponibilidad del paciente (RN-04) y bloqueo por penalizaciones (RN-05).")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cita reservada"),
            @ApiResponse(responseCode = "400",
                    description = "Datos inválidos, franja fuera del horario de atención o fecha en el pasado",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Paciente o médico no encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409",
                    description = "Franja ocupada (médico o paciente) o paciente bloqueado por penalizaciones",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping
    public ResponseEntity<CitaResponse> reservar(@Valid @RequestBody CitaRequest request) {
        CitaResponse response = citaService.reservar(request);
        return ResponseEntity
                .created(URI.create("/api/v1/citas/" + response.id()))
                .body(response);
    }

    @Operation(summary = "Listar citas con filtros opcionales",
            description = "RF-06: todos los filtros son opcionales y combinables. "
                    + "Las fechas usan formato ISO 8601 (yyyy-MM-dd'T'HH:mm:ss).")
    @GetMapping
    public ResponseEntity<List<CitaResponse>> listar(
            @Parameter(description = "Filtrar por médico", example = "1")
            @RequestParam(required = false) Long medicoId,
            @Parameter(description = "Filtrar por paciente", example = "1")
            @RequestParam(required = false) Long pacienteId,
            @Parameter(description = "Filtrar por estado")
            @RequestParam(required = false) EstadoCita estado,
            @Parameter(description = "Citas desde esta fecha/hora", example = "2026-08-03T00:00:00")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaInicio,
            @Parameter(description = "Citas hasta esta fecha/hora", example = "2026-08-07T23:59:59")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaFin) {
        return ResponseEntity.ok(
                citaService.listar(medicoId, pacienteId, estado, fechaInicio, fechaFin));
    }

    @Operation(summary = "Consultar una cita por id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cita encontrada"),
            @ApiResponse(responseCode = "404", description = "Cita no encontrada",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<CitaResponse> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(citaService.obtenerPorId(id));
    }

    @Operation(summary = "Cancelar una cita",
            description = "RF-05: cambia la cita a CANCELADA y registra la fecha de cancelación. "
                    + "Si se cancela con menos de 2 horas de antelación se registra una penalización "
                    + "para el paciente (RN-05).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cita cancelada"),
            @ApiResponse(responseCode = "404", description = "Cita no encontrada",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "La cita no está en estado PROGRAMADA",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PatchMapping("/{id}/cancelar")
    public ResponseEntity<CitaResponse> cancelar(@PathVariable Long id) {
        return ResponseEntity.ok(citaService.cancelar(id));
    }

    @Operation(summary = "Reprogramar una cita",
            description = "RN-06: valida el nuevo horario, cancela la cita original (aplicando RN-05 "
                    + "si la cancelación es tardía) y crea una nueva cita, todo en una única transacción. "
                    + "Devuelve la nueva cita.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cita reprogramada (se devuelve la nueva cita)"),
            @ApiResponse(responseCode = "400", description = "Nuevo horario fuera del horario de atención",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Cita no encontrada",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409",
                    description = "Nueva franja ocupada o la cita no está en estado PROGRAMADA",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PatchMapping("/{id}/reprogramar")
    public ResponseEntity<CitaResponse> reprogramar(@PathVariable Long id,
                                                    @Valid @RequestBody ReprogramacionRequest request) {
        return ResponseEntity.ok(citaService.reprogramar(id, request));
    }
}
