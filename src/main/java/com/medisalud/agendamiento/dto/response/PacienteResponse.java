package com.medisalud.agendamiento.dto.response;

import java.time.LocalDate;

public record PacienteResponse(
        Long id,
        String nombreCompleto,
        String documento,
        String telefono,
        String email,
        LocalDate fechaNacimiento
) {
}
