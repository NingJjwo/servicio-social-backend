package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.chatDTO.ChatDTO.MensajeRequestDTO;
import com.mgj.servicio_social.dto.chatDTO.ChatDTO.MensajeResponseDTO;
import com.mgj.servicio_social.dto.chatDTO.ChatDTO.SalaCreationResult;
import com.mgj.servicio_social.dto.chatDTO.ChatDTO.SalaResponseDTO;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.service.ChatService;
import com.mgj.servicio_social.service.IFileStorageService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
@Tag(name = "Chat", description = "Mensajería directa entre Estudiantes y Entidades")
public class ChatController {

    private final ChatService chatService;
    private final IFileStorageService fileStorageService;

    @Value("${app.chat-folder}")
    private String chatFolder;

    @GetMapping("/salas")
    @PreAuthorize("hasAnyRole('Estudiante', 'Entidad', 'Coordinador')")
    @Operation(summary = "Obtener salas del usuario", description = "Devuelve las salas de chat asociadas al usuario actual (Estudiante o Entidad).")
    public GenericListData<SalaResponseDTO> getSalas() {
        return GenericListData.<SalaResponseDTO>builder().data(chatService.getSalasParaUsuario()).build();
    }

    @PostMapping("/salas")
    @PreAuthorize("hasAnyRole('Estudiante', 'Entidad', 'Coordinador')")
    @Operation(summary = "Crear u obtener sala", description = "Crea o devuelve una sala existente entre el estudiante y la entidad dados.")
    public ResponseEntity<SalaResponseDTO> getOrCreateSala(
            @RequestParam UUID estudianteId,
            @RequestParam UUID entidadId) {
        SalaCreationResult result = chatService.getOrCreateSala(estudianteId, entidadId);
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.dto());
    }


    @GetMapping("/salas/{salaId}/mensajes")
    @PreAuthorize("hasAnyRole('Estudiante', 'Entidad', 'Coordinador')")
    @Operation(summary = "Obtener historial de mensajes", description = "Devuelve todos los mensajes de una sala y los marca como leídos para el usuario actual.")
    public GenericListData<MensajeResponseDTO> getMensajes(
            @Parameter(description = "ID de la sala de chat") @PathVariable UUID salaId) {
        return GenericListData.<MensajeResponseDTO>builder().data(chatService.getMensajesPorSala(salaId)).build();
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping(value = "/salas/{salaId}/mensajes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('Estudiante', 'Entidad', 'Coordinador')")
    @Operation(summary = "Enviar mensaje", description = "Envía un mensaje de texto o archivo a una sala específica.")
    public MensajeResponseDTO enviarMensaje(
            @Parameter(description = "ID de la sala de chat") @PathVariable UUID salaId,
            @ModelAttribute MensajeRequestDTO requestDTO) {
        return chatService.enviarMensaje(salaId, requestDTO);
    }

    @GetMapping("/archivo/{fileName:.+}")
    @PreAuthorize("hasAnyRole('Estudiante', 'Entidad', 'Coordinador')")
    @Operation(summary = "Ver archivo adjunto del chat", description = "Permite visualizar o descargar el archivo adjunto en tiempo real.")
    public ResponseEntity<Resource> verArchivo(@PathVariable String fileName) {
        Resource resource = fileStorageService.loadFileAsResource(chatFolder, fileName);
        MediaType mediaType = MediaTypeFactory.getMediaType(resource).orElse(MediaType.APPLICATION_OCTET_STREAM);

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }
}