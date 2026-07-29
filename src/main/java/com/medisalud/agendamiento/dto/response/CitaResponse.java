package com.medisalud.agendamiento.dto.response;

import com.medisalud.agendamiento.entity.EstadoCita;
import java.time.LocalDateTime;

public record CitaResponse(
        Long id,
        Long pacienteId,
        String pacienteNombre,
        Long medicoId,
        String medicoNombre,
        String especialidad,
        LocalDateTime fechaHora,
        EstadoCita estado,
        LocalDateTime fechaCancelacion
) {
}
