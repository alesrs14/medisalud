package com.medisalud.agendamiento.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Datos para registrar un médico")
public record MedicoRequest(

        @Schema(description = "Nombre completo del médico", example = "Dra. María González",
                minLength = 3, maxLength = 100)
        @NotBlank(message = "{validation.nombreCompleto.required}")
        @Size(min = 3, max = 100, message = "{validation.nombreCompleto.size}")
        String nombreCompleto,

        @Schema(description = "Especialidad médica", example = "Cardiología")
        @NotBlank(message = "{validation.medico.especialidad.required}")
        @Size(max = 100, message = "{validation.medico.especialidad.size}")
        String especialidad,

        @Schema(description = "Teléfono de contacto (opcional, mínimo 7 dígitos)",
                example = "555-1001", nullable = true)
        @Pattern(regexp = "^[0-9+()\\-\\s]{7,20}$",
                message = "{validation.telefono.pattern}")
        String telefono,

        @Schema(description = "Email de contacto (opcional)",
                example = "maria.gonzalez@medisalud.com", nullable = true)
        @Email(message = "{validation.email.format}")
        @Size(max = 150, message = "{validation.email.size}")
        String email
) {
}
