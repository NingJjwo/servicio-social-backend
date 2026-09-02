package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.chatDTO.ChatDTO.MensajeRequestDTO;
import com.mgj.servicio_social.dto.chatDTO.ChatDTO.MensajeResponseDTO;
import com.mgj.servicio_social.dto.chatDTO.ChatDTO.SalaResponseDTO;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import com.mgj.servicio_social.service.IFileStorageService;
import org.springframework.beans.factory.annotation.Value;

import java.util.List;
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

    @Operation(summary = "Obtener salas del usuario", description = "Devuelve las salas de chat asociadas al usuario actual (Estudiante o Entidad).")
    @GetMapping("/salas")
    @PreAuthorize("hasAnyRole('Estudiante', 'Entidad', 'Coordinador')")
    public ResponseEntity<ModeloGenerico> getSalas() {
        List<SalaResponseDTO> list = chatService.getSalasParaUsuario();
        return ResponseEntity.ok(GenericListData.<SalaResponseDTO>builder().data(list).build());
    }

    @Operation(summary = "Crear u obtener sala", description = "Crea o devuelve una sala existente entre el estudiante y la entidad dados.")
    @PostMapping("/salas")
    @PreAuthorize("hasAnyRole('Estudiante', 'Entidad', 'Coordinador')")
    public ResponseEntity<SalaResponseDTO> getOrCreateSala(
            @RequestParam UUID estudianteId,
            @RequestParam UUID entidadId) {
        return ResponseEntity.ok(chatService.getOrCreateSala(estudianteId, entidadId));
    }

    @Operation(summary = "Obtener historial de mensajes", description = "Devuelve todos los mensajes de una sala y los marca como leídos para el usuario actual.")
    @GetMapping("/salas/{salaId}/mensajes")
    @PreAuthorize("hasAnyRole('Estudiante', 'Entidad', 'Coordinador')")
    public ResponseEntity<ModeloGenerico> getMensajes(
            @Parameter(description = "ID de la sala de chat") @PathVariable UUID salaId) {
        List<MensajeResponseDTO> list = chatService.getMensajesPorSala(salaId);
        return ResponseEntity.ok(GenericListData.<MensajeResponseDTO>builder().data(list).build());
    }

    @Operation(summary = "Enviar mensaje", description = "Envía un mensaje de texto o archivo a una sala específica.")
    @PostMapping(value = "/salas/{salaId}/mensajes", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('Estudiante', 'Entidad', 'Coordinador')")
    public ResponseEntity<MensajeResponseDTO> enviarMensaje(
            @Parameter(description = "ID de la sala de chat") @PathVariable UUID salaId,
            @ModelAttribute MensajeRequestDTO requestDTO) {
        return new ResponseEntity<>(chatService.enviarMensaje(salaId, requestDTO), HttpStatus.CREATED);
    }

    @Operation(summary = "Ver archivo adjunto del chat", description = "Permite visualizar o descargar el archivo adjunto en tiempo real.")
    @GetMapping("/archivo/{fileName:.+}")
    @PreAuthorize("hasAnyRole('Estudiante', 'Entidad', 'Coordinador')")
    public ResponseEntity<Resource> verArchivo(@PathVariable String fileName) {
        Resource resource = fileStorageService.loadFileAsResource(chatFolder, fileName);
        MediaType mediaType = MediaTypeFactory.getMediaType(resource).orElse(MediaType.APPLICATION_OCTET_STREAM);

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }
}
