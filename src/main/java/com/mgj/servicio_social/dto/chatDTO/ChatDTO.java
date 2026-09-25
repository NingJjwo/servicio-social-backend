package com.mgj.servicio_social.dto.chatDTO;

import org.springframework.web.multipart.MultipartFile;

import java.sql.Timestamp;
import java.util.UUID;

public class ChatDTO {

    public record MensajeRequestDTO(
            String contenido,
            MultipartFile archivo
    ) {}

    public record MensajeResponseDTO(
            UUID id,
            UUID salaId,
            UUID enviadoPorId,
            Boolean esEstudiante,
            String contenido,
            String archivo,
            Boolean leido,
            Timestamp fechaCreacion
    ) {}

    public record SalaResponseDTO(
            UUID id,
            UUID estudianteId,
            String estudianteNombre,
            UUID entidadId,
            String entidadNombre,
            Timestamp fechaCreacion
    ) {}

    public record SalaCreationResult(
            SalaResponseDTO dto,
            boolean created
    ) {}
}

