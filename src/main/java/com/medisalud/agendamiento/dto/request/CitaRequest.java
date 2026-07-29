package com.medisalud.agendamiento.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Schema(description = "Datos para reservar una cita médica")
public record CitaRequest(

        @Schema(description = "Id del paciente registrado", example = "1")
        @NotNull(message = "{validation.cita.pacienteId.required}")
        Long pacienteId,

        @Schema(description = "Id del médico registrado", example = "1")
        @NotNull(message = "{validation.cita.medicoId.required}")
        Long medicoId,

        @Schema(description = "Inicio de la franja de 30 minutos (ISO 8601). "
                + "Debe estar dentro del horario de atención: L-V 08:00-18:00, sábados 08:00-13:00",
                example = "2026-08-03T10:00:00")
        @NotNull(message = "{validation.cita.fechaHora.required}")
        LocalDateTime fechaHora
) {
}
