package com.mgj.servicio_social.dto.ActividadDTO;

import org.springframework.web.multipart.MultipartFile;
import java.util.UUID;

public record ActividadEstudianteRequestDTO(
        UUID idActividad,
        UUID idEstudiante,
        MultipartFile archivoEvidencia,
        String retroalimentacionEst) {
}
