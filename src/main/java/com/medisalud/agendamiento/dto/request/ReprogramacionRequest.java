package com.medisalud.agendamiento.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Schema(description = "Nuevo horario para reprogramar una cita (RN-06)")
public record ReprogramacionRequest(

        @Schema(description = "Inicio de la nueva franja de 30 minutos (ISO 8601)",
                example = "2026-08-03T11:00:00")
        @NotNull(message = "{validation.reprogramacion.nuevaFechaHora.required}")
        LocalDateTime nuevaFechaHora
) {
}
