package com.medisalud.agendamiento.mapper;

import com.medisalud.agendamiento.dto.response.CitaResponse;
import com.medisalud.agendamiento.entity.Cita;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CitaMapper {

    @Mapping(source = "paciente.id", target = "pacienteId")
    @Mapping(source = "paciente.nombreCompleto", target = "pacienteNombre")
    @Mapping(source = "medico.id", target = "medicoId")
    @Mapping(source = "medico.nombreCompleto", target = "medicoNombre")
    @Mapping(source = "medico.especialidad", target = "especialidad")
    CitaResponse toResponse(Cita cita);

    List<CitaResponse> toResponseList(List<Cita> citas);
}
