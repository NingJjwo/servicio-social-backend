package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.adelanto.AdelantoHorasRequestDTO;
import com.mgj.servicio_social.dto.adelanto.AdelantoHorasResponseDTO;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.AdelantoHoras;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.AdelantoHorasRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.util.SecurityUtils;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdelantoHorasService {

    private final AuditoriaService auditoriaService;

    private final AdelantoHorasRepository adelantoHorasRepository;
    private final UsuarioRepository usuarioRepository;

    @Transactional
    public AdelantoHorasResponseDTO registrarAdelanto(AdelantoHorasRequestDTO dto) {
        Usuario estudiante = resolveEstudiante(dto.idEstudiante());
        UUID idCoordinador = resolveCurrentCoordinadorId();
        Usuario coordinador = usuarioRepository.getReferenceById(idCoordinador);

        AdelantoHoras adelanto = AdelantoHoras.builder()
                .cantidadHoras(dto.cantidadHoras())
                .actividadesRealizadas(dto.actividadesRealizadas())
                .justificacion(dto.justificacion())
                .fechaRegistro(LocalDateTime.now())
                .estudiante(estudiante)
                .registradoPor(coordinador)
                .build();

        adelanto = adelantoHorasRepository.save(adelanto);

        auditoriaService.registrar(idCoordinador, "CREACION",
                "Adelanto de horas registrado: estudiante=" + estudiante.getId()
                        + ", horas=" + dto.cantidadHoras());

        return AdelantoHorasResponseDTO.from(adelanto);
    }

    @Transactional(readOnly = true)
    public List<AdelantoHorasResponseDTO> listarAdelantosPorEstudiante(UUID estudianteId) {
        return toSortedResponse(adelantoHorasRepository.findByEstudiante_Id(estudianteId));
    }

    @Transactional(readOnly = true)
    public List<AdelantoHorasResponseDTO> listarTodas() {
        return toSortedResponse(adelantoHorasRepository.findAll());
    }

    @Transactional
    public void eliminarAdelanto(UUID idAdelanto) {
        AdelantoHoras adelanto = adelantoHorasRepository.findById(idAdelanto)
                .orElseThrow(() -> new ResourceNotFoundException("Adelanto de horas no encontrado"));

        UUID coordinadorId = adelanto.getRegistradoPor().getId();
        String detalle = "Adelanto de horas eliminado: estudiante=" + adelanto.getEstudiante().getId()
                + ", horas=" + adelanto.getCantidadHoras();

        adelantoHorasRepository.delete(adelanto);

        auditoriaService.registrar(coordinadorId, "ELIMINACION", detalle);
    }

    private List<AdelantoHorasResponseDTO> toSortedResponse(List<AdelantoHoras> adelantos) {
        return adelantos.stream()
                .sorted(Comparator.comparing(AdelantoHoras::getFechaRegistro).reversed())
                .map(AdelantoHorasResponseDTO::from)
                .toList();
    }

    private Usuario resolveEstudiante(UUID id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Estudiante no encontrado"));
    }

    private UUID resolveCurrentCoordinadorId() {
        UUID idCoordinador = SecurityUtils.getCurrentUserId();
        if (idCoordinador == null) {
            throw new BadRequestException("No se pudo identificar al coordinador desde el token");
        }
        return idCoordinador;
    }
}
