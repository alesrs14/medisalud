package com.medisalud.agendamiento.service;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;

public final class HorarioAtencion {

    public static final LocalTime APERTURA = LocalTime.of(8, 0);
    public static final LocalTime CIERRE_ENTRE_SEMANA = LocalTime.of(18, 0);
    public static final LocalTime CIERRE_SABADO = LocalTime.of(13, 0);
    public static final int DURACION_FRANJA_MINUTOS = 30;

    private HorarioAtencion() {
    }

    /**
     * Hora de cierre para un día dado, o {@code null} si no hay atención (domingo).
     */
    public static LocalTime cierreDelDia(DayOfWeek dia) {
        if (dia == DayOfWeek.SUNDAY) {
            return null;
        }
        return dia == DayOfWeek.SATURDAY ? CIERRE_SABADO : CIERRE_ENTRE_SEMANA;
    }

    /**
     * Valida que la fecha/hora corresponda al inicio exacto de una franja
     * de 30 minutos dentro del horario laboral.
     */
    public static boolean esFranjaValida(LocalDateTime fechaHora) {
        LocalTime cierre = cierreDelDia(fechaHora.getDayOfWeek());
        if (cierre == null) {
            return false;
        }
        if (fechaHora.getSecond() != 0 || fechaHora.getNano() != 0) {
            return false;
        }
        int minuto = fechaHora.getMinute();
        if (minuto != 0 && minuto != DURACION_FRANJA_MINUTOS) {
            return false;
        }
        LocalTime hora = fechaHora.toLocalTime();
        return !hora.isBefore(APERTURA) && hora.isBefore(cierre);
    }
}
