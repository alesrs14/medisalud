package com.medisalud.agendamiento.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

@Schema(description = "Datos para registrar un paciente")
public record PacienteRequest(

        @Schema(description = "Nombre completo del paciente", example = "Juan Pérez",
                minLength = 3, maxLength = 100)
        @NotBlank(message = "{validation.nombreCompleto.required}")
        @Size(min = 3, max = 100, message = "{validation.nombreCompleto.size}")
        String nombreCompleto,

        @Schema(description = "Documento de identidad (único en el sistema)", example = "10203040",
                minLength = 7, maxLength = 20)
        @NotBlank(message = "{validation.paciente.documento.required}")
        @Size(min = 7, max = 20, message = "{validation.paciente.documento.size}")
        String documento,

        @Schema(description = "Teléfono de contacto (mínimo 7 dígitos)", example = "3001234567")
        @NotBlank(message = "{validation.paciente.telefono.required}")
        @Pattern(regexp = "^[0-9+()\\-\\s]{7,20}$",
                message = "{validation.telefono.pattern}")
        String telefono,

        @Schema(description = "Email de contacto", example = "juan.perez@mail.com")
        @NotBlank(message = "{validation.paciente.email.required}")
        @Email(message = "{validation.email.format}")
        @Size(max = 150, message = "{validation.email.size}")
        String email,

        @Schema(description = "Fecha de nacimiento (opcional; si no se envía se asume edad 0). "
                + "No puede ser futura (RN-03)", example = "1990-05-20", nullable = true)
        @PastOrPresent(message = "{validation.paciente.fechaNacimiento.pastOrPresent}")
        LocalDate fechaNacimiento
) {
}
