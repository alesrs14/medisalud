package com.medisalud.agendamiento.dto.response;

public record MedicoResponse(
        Long id,
        String nombreCompleto,
        String especialidad,
        String telefono,
        String email
) {
}
