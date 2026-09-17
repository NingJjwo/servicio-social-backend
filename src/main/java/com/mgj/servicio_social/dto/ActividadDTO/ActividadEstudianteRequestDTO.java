package com.mgj.servicio_social.dto.ActividadDTO;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public record ActividadEstudianteRequestDTO(
        @NotNull(message = "El ID de la actividad es obligatorio")
        UUID idActividad,

        @NotNull(message = "El ID del estudiante es obligatorio")
        UUID idEstudiante,

        MultipartFile archivoEvidencia,

        @Size(max = 2000, message = "La retroalimentación no puede superar los 2000 caracteres")
        String retroalimentacionEst) {
}
