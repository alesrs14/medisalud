package com.medisalud.agendamiento.controller;

import com.medisalud.agendamiento.dto.request.MedicoRequest;
import com.medisalud.agendamiento.dto.response.DisponibilidadResponse;
import com.medisalud.agendamiento.dto.response.MedicoResponse;
import com.medisalud.agendamiento.exception.ErrorResponse;
import com.medisalud.agendamiento.service.DisponibilidadService;
import com.medisalud.agendamiento.service.MedicoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/medicos")
@RequiredArgsConstructor
@Tag(name = "Médicos", description = "Registro y consulta de médicos y de su disponibilidad (RF-01, RF-04)")
public class MedicoController {

    private final MedicoService medicoService;
    private final DisponibilidadService disponibilidadService;

    @Operation(summary = "Registrar un médico",
            description = "RF-01: registra un médico con nombre, especialidad y datos de contacto opcionales.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Médico registrado"),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping
    public ResponseEntity<MedicoResponse> crear(@Valid @RequestBody MedicoRequest request) {
        MedicoResponse response = medicoService.crear(request);
        return ResponseEntity
                .created(URI.create("/api/v1/medicos/" + response.id()))
                .body(response);
    }

    @Operation(summary = "Listar todos los médicos")
    @GetMapping
    public ResponseEntity<List<MedicoResponse>> listar() {
        return ResponseEntity.ok(medicoService.listar());
    }

    @Operation(summary = "Consultar un médico por id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Médico encontrado"),
            @ApiResponse(responseCode = "404", description = "Médico no encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<MedicoResponse> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(medicoService.obtenerPorId(id));
    }

    @Operation(summary = "Consultar franjas disponibles de un médico",
            description = "RF-04: devuelve las franjas de 30 minutos libres del médico en el rango "
                    + "de fechas (máximo 31 días), excluyendo las ocupadas por citas PROGRAMADAS, "
                    + "las ya transcurridas y los domingos.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Disponibilidad calculada"),
            @ApiResponse(responseCode = "400", description = "Rango de fechas inválido",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Médico no encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{id}/disponibilidad")
    public ResponseEntity<DisponibilidadResponse> disponibilidad(
            @PathVariable Long id,
            @Parameter(description = "Fecha inicial del rango (ISO: yyyy-MM-dd)", example = "2026-08-03")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @Parameter(description = "Fecha final del rango (ISO: yyyy-MM-dd)", example = "2026-08-07")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin) {
        return ResponseEntity.ok(
                disponibilidadService.consultarDisponibilidad(id, fechaInicio, fechaFin));
    }
}
