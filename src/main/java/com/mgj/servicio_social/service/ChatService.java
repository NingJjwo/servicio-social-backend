package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.chatDTO.ChatDTO.MensajeRequestDTO;
import com.mgj.servicio_social.dto.chatDTO.ChatDTO.MensajeResponseDTO;
import com.mgj.servicio_social.dto.chatDTO.ChatDTO.SalaCreationResult;
import com.mgj.servicio_social.dto.chatDTO.ChatDTO.SalaResponseDTO;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.MensajeChat;
import com.mgj.servicio_social.model.SalaDeChat;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.EntidadRepository;
import com.mgj.servicio_social.repository.MensajeChatRepository;
import com.mgj.servicio_social.repository.PostulacionEstudianteRepository;
import com.mgj.servicio_social.repository.SalaDeChatRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.util.SecurityUtils;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final AuditoriaService auditoriaService;
    private final SimpMessagingTemplate messagingTemplate;
    private final IFileStorageService fileStorageService;

    private final SalaDeChatRepository salaRepository;
    private final MensajeChatRepository mensajeRepository;
    private final UsuarioRepository usuarioRepository;
    private final EntidadRepository entidadRepository;
    private final PostulacionEstudianteRepository postulacionRepository;

    @Value("${app.chat-folder}")
    private String chatFolder;

    @Transactional
    public SalaCreationResult getOrCreateSala(UUID estudianteId, UUID entidadId) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Usuario currentUser = resolveUsuario(currentUserId);

        authorizeUsuarioContraSala(currentUser, currentUserId, estudianteId, entidadId);

        Usuario estudiante = resolveUsuario(estudianteId);
        Entidad entidad = entidadRepository.findById(entidadId)
                .orElseThrow(() -> new ResourceNotFoundException("Entidad no encontrada"));

        authorizeEstudianteConEntidad(estudiante, estudianteId, entidadId);

        return resolverOCrearSala(estudiante, entidad, currentUserId);
    }

    @Transactional(readOnly = true)
    public List<SalaResponseDTO> getSalasParaUsuario() {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Usuario currentUser = resolveUsuario(currentUserId);

        return Stream.<List<SalaDeChat>>of(
                        salaRepository.findByEstudiante_Id(currentUserId),
                        currentUser.getEntidadEducativa() != null
                                ? salaRepository.findByEntidad_Id(currentUser.getEntidadEducativa().getId())
                                : List.of(),
                        currentUser.getEntidadSs() != null
                                ? salaRepository.findByEntidad_Id(currentUser.getEntidadSs().getId())
                                : List.of())
                .flatMap(List::stream)
                .distinct()
                .map(this::mapSalaToDTO)
                .toList();
    }

    @Transactional
    public MensajeResponseDTO enviarMensaje(UUID salaId, MensajeRequestDTO requestDTO) {
        validarContenidoMensaje(requestDTO);

        UUID currentUserId = SecurityUtils.getCurrentUserId();
        SalaDeChat sala = salaRepository.findById(salaId)
                .orElseThrow(() -> new ResourceNotFoundException("Sala de chat no encontrada"));
        Usuario currentUser = resolveUsuario(currentUserId);

        boolean esEstudiante = validarPerteneceASala(currentUser, sala);

        String archivoNombre = resolverArchivo(salaId, requestDTO);

        MensajeChat guardado = guardarMensaje(sala, currentUserId, esEstudiante, requestDTO, archivoNombre);
        MensajeResponseDTO responseDTO = mapMensajeToDTO(guardado);

        messagingTemplate.convertAndSend("/topic/salas/" + salaId, responseDTO);

        return responseDTO;
    }

    @Transactional
    public List<MensajeResponseDTO> getMensajesPorSala(UUID salaId) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        SalaDeChat sala = salaRepository.findById(salaId)
                .orElseThrow(() -> new ResourceNotFoundException("Sala de chat no encontrada"));
        Usuario currentUser = resolveUsuario(currentUserId);

        validarPerteneceASala(currentUser, sala);

        mensajeRepository.marcarMensajesComoLeidos(salaId, currentUserId);

        return mensajeRepository.findBySala_IdOrderByFechaCreacionAsc(salaId).stream()
                .map(this::mapMensajeToDTO)
                .toList();
    }

    private void validarContenidoMensaje(MensajeRequestDTO requestDTO) {
        boolean sinTexto = requestDTO.contenido() == null || requestDTO.contenido().trim().isBlank();
        boolean sinArchivo = requestDTO.archivo() == null || requestDTO.archivo().isEmpty();
        if (sinTexto && sinArchivo) {
            throw new BadRequestException("El mensaje no puede estar vacío");
        }
    }

    private MensajeChat guardarMensaje(SalaDeChat sala, UUID currentUserId, boolean esEstudiante,
                                       MensajeRequestDTO requestDTO, String archivoNombre) {
        MensajeChat mensaje = MensajeChat.builder()
                .sala(sala)
                .enviadoPorId(currentUserId)
                .esEstudiante(esEstudiante)
                .contenido(requestDTO.contenido())
                .archivo(archivoNombre)
                .leido(false)
                .build();
        return mensajeRepository.save(mensaje);
    }

    private void authorizeUsuarioContraSala(Usuario currentUser, UUID currentUserId, UUID estudianteId, UUID entidadId) {
        boolean esEstudiante = currentUserId.equals(estudianteId);
        boolean esEntidad = currentUser.perteneceAEntidad(entidadId);
        if (!esEstudiante && !esEntidad) {
            throw new BadRequestException("No tienes permiso para crear o acceder a esta sala de chat.");
        }
    }

    private void authorizeEstudianteConEntidad(Usuario estudiante, UUID estudianteId, UUID entidadId) {
        boolean esEntidadEducativa = estudiante.perteneceAEntidadEducativa(entidadId);
        boolean esEntidadAsignada = tienePostulacionAceptadaAEntidad(estudianteId, entidadId);
        if (!esEntidadEducativa && !esEntidadAsignada) {
            throw new BadRequestException("El estudiante no está asociado a esta entidad.");
        }
    }

    private SalaCreationResult resolverOCrearSala(Usuario estudiante, Entidad entidad, UUID currentUserId) {
        return salaRepository.findByEstudiante_IdAndEntidad_Id(estudiante.getId(), entidad.getId())
                .map(sala -> new SalaCreationResult(mapSalaToDTO(sala), false))
                .orElseGet(() -> {
                    SalaDeChat nuevaSala = SalaDeChat.builder()
                            .estudiante(estudiante)
                            .entidad(entidad)
                            .build();
                    SalaDeChat guardada = salaRepository.save(nuevaSala);
                    auditoriaService.registrar(currentUserId, "CREACION", "Sala de chat creada. ID: " + guardada.getId());
                    return new SalaCreationResult(mapSalaToDTO(guardada), true);
                });
    }

    private String resolverArchivo(UUID salaId, MensajeRequestDTO requestDTO) {
        if (requestDTO.archivo() == null || requestDTO.archivo().isEmpty()) {
            return null;
        }
        String fileName = "chat_" + salaId + "_" + System.currentTimeMillis();
        return fileStorageService.storeFile(requestDTO.archivo(), chatFolder, fileName);
    }

    private Usuario resolveUsuario(UUID usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario actual no encontrado"));
    }

    private boolean validarPerteneceASala(Usuario currentUser, SalaDeChat sala) {
        if (!sala.pertenece(currentUser)) {
            throw new AccessDeniedException("No perteneces a esta sala de chat");
        }
        return sala.esEstudiante(currentUser.getId());
    }

    private boolean tienePostulacionAceptadaAEntidad(UUID estudianteId, UUID entidadId) {
        return postulacionRepository.findByEstudiante_IdAndEstado(estudianteId, true).stream()
                .anyMatch(p -> p.entidadAsignada() != null && entidadId.equals(p.entidadAsignada().getId()));
    }

    private SalaResponseDTO mapSalaToDTO(SalaDeChat sala) {
        return new SalaResponseDTO(
                sala.getId(),
                sala.getEstudiante().getId(),
                sala.getEstudiante().nombreCompleto(),
                sala.getEntidad().getId(),
                sala.getEntidad().getNombre(),
                sala.getFechaCreacion()
        );
    }

    private MensajeResponseDTO mapMensajeToDTO(MensajeChat mensaje) {
        return new MensajeResponseDTO(
                mensaje.getId(),
                mensaje.getSala().getId(),
                mensaje.getEnviadoPorId(),
                mensaje.getEsEstudiante(),
                mensaje.getContenido(),
                mensaje.getArchivo(),
                mensaje.getLeido(),
                mensaje.getFechaCreacion()
        );
    }
}