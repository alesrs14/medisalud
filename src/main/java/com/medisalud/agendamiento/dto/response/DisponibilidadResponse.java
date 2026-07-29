package com.medisalud.agendamiento.dto.response;

import java.time.LocalDate;
import java.util.List;

public record DisponibilidadResponse(
        Long medicoId,
        String medicoNombre,
        LocalDate fechaInicio,
        LocalDate fechaFin,
        int totalFranjasDisponibles,
        List<FranjaDisponibleResponse> franjas
) {
}
