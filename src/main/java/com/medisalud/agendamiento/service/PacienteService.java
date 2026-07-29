package com.medisalud.agendamiento.service;

import com.medisalud.agendamiento.common.MensajeResolver;
import com.medisalud.agendamiento.common.TipoRecurso;
import com.medisalud.agendamiento.dto.request.PacienteRequest;
import com.medisalud.agendamiento.dto.response.PacienteResponse;
import com.medisalud.agendamiento.entity.Paciente;
import com.medisalud.agendamiento.exception.ConflictException;
import com.medisalud.agendamiento.exception.ResourceNotFoundException;
import com.medisalud.agendamiento.mapper.PacienteMapper;
import com.medisalud.agendamiento.repository.PacienteRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PacienteService {

    private final PacienteRepository pacienteRepository;
    private final PacienteMapper pacienteMapper;
    private final MensajeResolver mensajes;

    @Transactional
    public PacienteResponse crear(PacienteRequest request) {
        if (pacienteRepository.existsByDocumento(request.documento())) {
            throw new ConflictException(
                    mensajes.get("error.paciente.documentoDuplicado", request.documento()));
        }
        Paciente paciente = pacienteRepository.save(pacienteMapper.toEntity(request));
        log.info("Paciente registrado: id={}", paciente.getId());
        return pacienteMapper.toResponse(paciente);
    }

    @Transactional(readOnly = true)
    public List<PacienteResponse> listar() {
        return pacienteMapper.toResponseList(pacienteRepository.findAll());
    }

    @Transactional(readOnly = true)
    public PacienteResponse obtenerPorId(Long id) {
        return pacienteRepository.findById(id)
                .map(pacienteMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        mensajes.recursoNoEncontrado(TipoRecurso.PACIENTE, id)));
    }
}
