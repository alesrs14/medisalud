package com.medisalud.agendamiento.service;

import com.medisalud.agendamiento.common.MensajeResolver;
import com.medisalud.agendamiento.common.TipoRecurso;
import com.medisalud.agendamiento.dto.request.MedicoRequest;
import com.medisalud.agendamiento.dto.response.MedicoResponse;
import com.medisalud.agendamiento.entity.Medico;
import com.medisalud.agendamiento.exception.ResourceNotFoundException;
import com.medisalud.agendamiento.mapper.MedicoMapper;
import com.medisalud.agendamiento.repository.MedicoRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class MedicoService {

    private final MedicoRepository medicoRepository;
    private final MedicoMapper medicoMapper;
    private final MensajeResolver mensajes;

    @Transactional
    public MedicoResponse crear(MedicoRequest request) {
        Medico medico = medicoRepository.save(medicoMapper.toEntity(request));
        log.info("Médico registrado: id={}, especialidad={}", medico.getId(), medico.getEspecialidad());
        return medicoMapper.toResponse(medico);
    }

    @Transactional(readOnly = true)
    public List<MedicoResponse> listar() {
        return medicoMapper.toResponseList(medicoRepository.findAll());
    }

    @Transactional(readOnly = true)
    public MedicoResponse obtenerPorId(Long id) {
        return medicoRepository.findById(id)
                .map(medicoMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        mensajes.recursoNoEncontrado(TipoRecurso.MEDICO, id)));
    }
}
