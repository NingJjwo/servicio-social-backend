package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.chatDTO.ChatDTO.MensajeRequestDTO;
import com.mgj.servicio_social.dto.chatDTO.ChatDTO.MensajeResponseDTO;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final AuditoriaService auditoriaService;
    private final SimpMessagingTemplate messagingTemplate;

    private final SalaDeChatRepository salaRepository;
    private final MensajeChatRepository mensajeRepository;
    private final UsuarioRepository usuarioRepository;
    private final EntidadRepository entidadRepository;
    private final PostulacionEstudianteRepository postulacionRepository;

    @Value("${app.chat-folder}")
    private String chatFolder;

    @Transactional
    public SalaResponseDTO getOrCreateSala(UUID estudianteId, UUID entidadId) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        Usuario currentUser = resolveUsuario(currentUserId);

        authorizeUsuarioContraSala(currentUser, currentUserId, estudianteId, entidadId);

        Usuario estudiante = resolveUsuario(estudianteId);
        Entidad entidad = entidadRepository.findById(entidadId)
                .orElseThrow(() -> new ResourceNotFoundException("Entidad no encontrada"));

        authorizeEstudianteConEntidad(estudiante, estudianteId, entidadId);

        SalaDeChat sala = resolverOCrearSala(estudiante, entidad, currentUserId);
        return mapSalaToDTO(sala);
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
        UUID currentUserId = SecurityUtils.getCurrentUserId();
        SalaDeChat sala = salaRepository.findById(salaId)
                .orElseThrow(() -> new ResourceNotFoundException("Sala de chat no encontrada"));
        Usuario currentUser = resolveUsuario(currentUserId);

        boolean esEstudiante = validarPerteneceASala(currentUser, sala);

        String archivoNombre = resolverArchivo(salaId, requestDTO, currentUserId);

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
        boolean esEntidad = perteneceAEntidad(currentUser, entidadId);
        if (!esEstudiante && !esEntidad) {
            throw new BadRequestException("No tienes permiso para crear o acceder a esta sala de chat.");
        }
    }

    private void authorizeEstudianteConEntidad(Usuario estudiante, UUID estudianteId, UUID entidadId) {
        boolean esEntidadEducativa = perteneceAEntidadEducativa(estudiante, entidadId);
        boolean esEntidadAsignada = tienePostulacionAceptadaAEntidad(estudianteId, entidadId);
        if (!esEntidadEducativa && !esEntidadAsignada) {
            throw new BadRequestException("El estudiante no está asociado a esta entidad.");
        }
    }

    private SalaDeChat resolverOCrearSala(Usuario estudiante, Entidad entidad, UUID currentUserId) {
        return salaRepository.findByEstudiante_IdAndEntidad_Id(estudiante.getId(), entidad.getId())
                .orElseGet(() -> {
                    SalaDeChat nuevaSala = SalaDeChat.builder()
                            .estudiante(estudiante)
                            .entidad(entidad)
                            .build();
                    SalaDeChat guardada = salaRepository.save(nuevaSala);
                    auditoriaService.registrar(currentUserId, "CREACION", "Sala de chat creada. ID: " + guardada.getId());
                    return guardada;
                });
    }

    private String resolverArchivo(UUID salaId, MensajeRequestDTO requestDTO, UUID currentUserId) {
        if (requestDTO.archivo() == null || requestDTO.archivo().isEmpty()) {
            return null;
        }
        return guardarArchivo(requestDTO.archivo(), salaId, currentUserId);
    }

    private Usuario resolveUsuario(UUID usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario actual no encontrado"));
    }

    private boolean validarPerteneceASala(Usuario currentUser, SalaDeChat sala) {
        boolean esEstudiante = sala.getEstudiante().getId().equals(currentUser.getId());
        if (esEstudiante || perteneceAEntidad(currentUser, sala.getEntidad().getId())) {
            return esEstudiante;
        }
        throw new BadRequestException("No perteneces a esta sala de chat");
    }

    private boolean perteneceAEntidad(Usuario usuario, UUID entidadId) {
        return (usuario.getEntidadEducativa() != null && usuario.getEntidadEducativa().getId().equals(entidadId)) ||
                (usuario.getEntidadSs() != null && usuario.getEntidadSs().getId().equals(entidadId));
    }

    private boolean perteneceAEntidadEducativa(Usuario estudiante, UUID entidadId) {
        return estudiante.getEntidadEducativa() != null && estudiante.getEntidadEducativa().getId().equals(entidadId);
    }

    private boolean tienePostulacionAceptadaAEntidad(UUID estudianteId, UUID entidadId) {
        return postulacionRepository.findByEstudiante_IdAndEstado(estudianteId, true).stream()
                .anyMatch(p -> p.getOfertaEntidad() != null
                        && p.getOfertaEntidad().getEntidad() != null
                        && p.getOfertaEntidad().getEntidad().getId().equals(entidadId));
    }

    private String guardarArchivo(MultipartFile file, UUID salaId, UUID usuarioId) {
        try {
            String extension = getFileExtension(file.getOriginalFilename());
            String nombreBase = "chat_" + salaId + "_" + System.currentTimeMillis();
            String nombreFinal = nombreBase + (extension.isEmpty() ? "" : "." + extension);

            Path root = Paths.get(chatFolder);
            if (!Files.exists(root)) {
                Files.createDirectories(root);
            }

            Files.copy(file.getInputStream(), root.resolve(nombreFinal), StandardCopyOption.REPLACE_EXISTING);
            return nombreFinal;
        } catch (IOException e) {
            throw new BadRequestException("Error al guardar el archivo adjunto: " + e.getMessage());
        }
    }

    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf(".") + 1);
    }

    private SalaResponseDTO mapSalaToDTO(SalaDeChat sala) {
        String estudianteNombre = sala.getEstudiante().getNombres() + " " + sala.getEstudiante().getApellidos();
        return new SalaResponseDTO(
                sala.getId(),
                sala.getEstudiante().getId(),
                estudianteNombre,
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