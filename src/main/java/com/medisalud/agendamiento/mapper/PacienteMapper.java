package com.medisalud.agendamiento.mapper;

import com.medisalud.agendamiento.dto.request.PacienteRequest;
import com.medisalud.agendamiento.dto.response.PacienteResponse;
import com.medisalud.agendamiento.entity.Paciente;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PacienteMapper {

    @Mapping(target = "id", ignore = true)
    Paciente toEntity(PacienteRequest request);

    PacienteResponse toResponse(Paciente paciente);

    List<PacienteResponse> toResponseList(List<Paciente> pacientes);
}
