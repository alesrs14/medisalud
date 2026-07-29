package com.medisalud.agendamiento.mapper;

import com.medisalud.agendamiento.dto.request.MedicoRequest;
import com.medisalud.agendamiento.dto.response.MedicoResponse;
import com.medisalud.agendamiento.entity.Medico;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface MedicoMapper {

    @Mapping(target = "id", ignore = true)
    Medico toEntity(MedicoRequest request);

    MedicoResponse toResponse(Medico medico);

    List<MedicoResponse> toResponseList(List<Medico> medicos);
}
