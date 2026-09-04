package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.adelanto.AdelantoHorasRequestDTO;
import com.mgj.servicio_social.dto.adelanto.AdelantoHorasResponseDTO;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.AdelantoHoras;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.AdelantoHorasRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdelantoHorasService {

    private final AdelantoHorasRepository adelantoHorasRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuditoriaService auditoriaService;

    @Transactional
    public AdelantoHorasResponseDTO registrarAdelanto(AdelantoHorasRequestDTO dto, UUID idCoordinador) {
        Usuario estudiante = usuarioRepository.findById(dto.idEstudiante())
                .orElseThrow(() -> new ResourceNotFoundException("Estudiante no encontrado"));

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

        return mapToResponse(adelanto);
    }

    @Transactional(readOnly = true)
    public List<AdelantoHorasResponseDTO> listarAdelantosPorEstudiante(UUID estudianteId) {
        return adelantoHorasRepository.findByEstudiante_Id(estudianteId).stream()
                .sorted((a, b) -> b.getFechaRegistro().compareTo(a.getFechaRegistro()))
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AdelantoHorasResponseDTO> listarTodas() {
        return adelantoHorasRepository.findAll().stream()
                .sorted((a, b) -> b.getFechaRegistro().compareTo(a.getFechaRegistro()))
                .map(this::mapToResponse)
                .collect(Collectors.toList());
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

    @Transactional(readOnly = true)
    public BigDecimal getTotalHorasAdelantadas(UUID estudianteId) {
        BigDecimal total = adelantoHorasRepository.sumHorasAdelantadasByEstudianteId(estudianteId);
        return total != null ? total : BigDecimal.ZERO;
    }

    private AdelantoHorasResponseDTO mapToResponse(AdelantoHoras a) {
        Usuario est = a.getEstudiante();
        return new AdelantoHorasResponseDTO(
                a.getId(),
                a.getCantidadHoras(),
                a.getActividadesRealizadas(),
                a.getJustificacion(),
                a.getFechaRegistro(),
                est.getId(),
                est.getNombres() + " " + est.getApellidos(),
                est.getIdentificacion(),
                a.getRegistradoPor().getId()
        );
    }
}
