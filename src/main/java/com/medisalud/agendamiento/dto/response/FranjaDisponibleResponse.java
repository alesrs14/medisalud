package com.medisalud.agendamiento.dto.response;

import java.time.LocalDateTime;

public record FranjaDisponibleResponse(
        LocalDateTime inicio,
        LocalDateTime fin
) {
}
