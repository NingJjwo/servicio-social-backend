package com.mgj.servicio_social.event.listener;

import com.mgj.servicio_social.event.BitacoraRechazadaEvent;
import com.mgj.servicio_social.event.CertificadoDisponibleEvent;
import com.mgj.servicio_social.event.NuevaEvidenciaActividadEvent;
import com.mgj.servicio_social.event.NuevaPlazaPublicadaEvent;
import com.mgj.servicio_social.event.PostulacionEstadoChangedEvent;
import com.mgj.servicio_social.event.UsuarioRegistradoEvent;
import com.mgj.servicio_social.model.Actividad;
import com.mgj.servicio_social.model.ActividadEstudiante;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.Municipio;
import com.mgj.servicio_social.model.OfertaEntidad;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.service.EmailService;
import com.mgj.servicio_social.util.UserNameFormatter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificacionEventListener {

    private final EmailService emailService;
    private final UsuarioRepository usuarioRepository;
    private final Keycloak keycloak;
    private final SimpMessagingTemplate messagingTemplate;

    @Value("${keycloak.realm}")
    private String realm;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handlePostulacionEstadoChanged(PostulacionEstadoChangedEvent event) {
        try {
            var post = event.getPostulacion();
            if (post == null || post.getEstudiante() == null) return;

            Usuario est = post.getEstudiante();
            String plazaTitulo = nombrePlaza(post.getOfertaEntidad());
            String entidadNombre = nombreEntidad(post.getOfertaEntidad());

            log.info("[Notificaciones] Notificando cambio de estado de postulación a estudiante={}", est.getCorreo());
            emailService.enviarNotificacionPostulacion(est.getCorreo(), UserNameFormatter.format(est), plazaTitulo, entidadNombre, event.isAceptada());

            enviarAUsuario(est, Map.of(
                    "tipo", "POSTULACION_ESTADO",
                    "titulo", event.isAceptada() ? "¡Postulación Aceptada!" : "Postulación No Seleccionada",
                    "plaza", plazaTitulo,
                    "estado", event.isAceptada(),
                    "fecha", LocalDateTime.now().toString()
            ));
        } catch (Exception e) {
            log.error("[Notificaciones] Error al procesar evento PostulacionEstadoChangedEvent: {}", e.getMessage(), e);
        }
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleBitacoraRechazada(BitacoraRechazadaEvent event) {
        try {
            var ae = event.getActividadEstudiante();
            if (ae == null || ae.getEstudiante() == null) return;

            Usuario est = ae.getEstudiante();
            Actividad actividad = ae.getActividad();
            String actividadTitulo = actividad != null ? actividad.getTitulo() : "Bitácora / Evidencia";
            Object horas = actividad != null ? actividad.getValorHoras() : 0;

            log.info("[Notificaciones] Notificando rechazo de bitácora a estudiante={}", est.getCorreo());
            emailService.enviarNotificacionBitacoraRechazada(est.getCorreo(), UserNameFormatter.format(est), actividadTitulo, horas, event.getMotivoRechazo());

            enviarAUsuario(est, Map.of(
                    "tipo", "BITACORA_RECHAZADA",
                    "titulo", "Evidencia Observada",
                    "actividad", actividadTitulo,
                    "motivo", event.getMotivoRechazo() != null ? event.getMotivoRechazo() : "",
                    "fecha", LocalDateTime.now().toString()
            ));
        } catch (Exception e) {
            log.error("[Notificaciones] Error al procesar evento BitacoraRechazadaEvent: {}", e.getMessage(), e);
        }
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleNuevaPlazaPublicada(NuevaPlazaPublicadaEvent event) {
        try {
            var oferta = event.getOferta();
            if (oferta == null) return;

            String plazaTitulo = oferta.getNombre();
            String entidadNombre = nombreEntidad(oferta);
            String municipio = nombreMunicipio(oferta);
            Integer cupos = oferta.getCupos() != null ? oferta.getCupos().intValue() : 0;

            List<Usuario> estudiantesActivos = usuarioRepository.findByActivo(true);
            log.info("[Notificaciones] Notificando nueva plaza '{}' a {} estudiantes activos", plazaTitulo, estudiantesActivos.size());

            messagingTemplate.convertAndSend("/topic/notificaciones", (Object) Map.of(
                    "tipo", "NUEVA_PLAZA",
                    "titulo", plazaTitulo,
                    "entidad", entidadNombre,
                    "municipio", municipio,
                    "cupos", cupos,
                    "fecha", LocalDateTime.now().toString()
            ));

            notificarPlazaAEstudiantes(estudiantesActivos, plazaTitulo, entidadNombre, municipio, cupos, oferta.getDescripcion());
        } catch (Exception e) {
            log.error("[Notificaciones] Error al procesar evento NuevaPlazaPublicadaEvent: {}", e.getMessage(), e);
        }
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleCertificadoDisponible(CertificadoDisponibleEvent event) {
        try {
            Usuario est = event.getEstudiante();
            if (est == null) return;

            String nombreEstudiante = UserNameFormatter.format(est);
            String fechaActual = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));

            log.info("[Notificaciones] Notificando disponibilidad de certificado a estudiante={}", est.getCorreo());
            emailService.enviarNotificacionCertificado(
                    est.getCorreo(),
                    nombreEstudiante,
                    nombreEstudiante,
                    event.getEvento(),
                    event.getGeneradoPor(),
                    fechaActual
            );

            enviarAUsuario(est, Map.of(
                    "tipo", "CERTIFICADO_DISPONIBLE",
                    "titulo", "Certificado Disponible",
                    "evento", event.getEvento(),
                    "fecha", LocalDateTime.now().toString()
            ));

            messagingTemplate.convertAndSend("/topic/notificaciones/coordinacion", (Object) Map.of(
                    "tipo", "CERTIFICADO_DISPONIBLE",
                    "titulo", "Certificado Estudiante Emitido/Validado",
                    "estudiante", nombreEstudiante,
                    "evento", event.getEvento(),
                    "fecha", LocalDateTime.now().toString()
            ));

            List<String> correosCoordinadores = obtenerCorreosCoordinadores();
            log.info("[Notificaciones] Notificando certificado a {} coordinador(es)", correosCoordinadores.size());

            notificarCoordinadoresCertificado(correosCoordinadores, nombreEstudiante, event.getEvento(), event.getGeneradoPor(), fechaActual);
        } catch (Exception e) {
            log.error("[Notificaciones] Error al procesar evento CertificadoDisponibleEvent: {}", e.getMessage(), e);
        }
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleNuevaEvidenciaActividad(NuevaEvidenciaActividadEvent event) {
        try {
            var ae = event.getActividadEstudiante();
            if (ae == null) return;

            String nombreEstudiante = ae.getEstudiante() != null ? UserNameFormatter.format(ae.getEstudiante()) : "Estudiante";
            String tituloActividad = ae.getActividad() != null ? ae.getActividad().getTitulo() : "Actividad";
            String entidadId = entidadIdDeActividad(ae);

            log.info("[Notificaciones] Notificando nueva evidencia enviada por {} para actividad '{}'", nombreEstudiante, tituloActividad);

            Map<String, Object> payload = Map.of(
                    "tipo", "ACTIVIDAD_POR_APROBAR",
                    "titulo", "Nueva evidencia por aprobar",
                    "mensaje", nombreEstudiante + " ha subido evidencia para la actividad: " + tituloActividad,
                    "estudiante", nombreEstudiante,
                    "actividad", tituloActividad,
                    "fecha", LocalDateTime.now().toString()
            );

            messagingTemplate.convertAndSend("/topic/notificaciones/entidad", (Object) payload);
            if (entidadId != null) {
                messagingTemplate.convertAndSend("/topic/notificaciones/entidad/" + entidadId, (Object) payload);
            }
        } catch (Exception e) {
            log.error("[Notificaciones] Error al procesar evento NuevaEvidenciaActividadEvent: {}", e.getMessage(), e);
        }
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleUsuarioRegistrado(UsuarioRegistradoEvent event) {
        try {
            Usuario usuario = event.getUsuario();
            if (usuario == null) return;

            log.info("[Notificaciones] Enviando correo de registro a usuario={}", usuario.getCorreo());
            emailService.sendStudentCredentials(
                    usuario.getCorreo(),
                    UserNameFormatter.format(usuario),
                    event.getClave());
        } catch (Exception e) {
            log.error("[Notificaciones] Error al procesar evento UsuarioRegistradoEvent: {}", e.getMessage(), e);
        }
    }

    private void enviarAUsuario(Usuario usuario, Map<String, Object> payload) {
        if (usuario.getId() != null) {
            messagingTemplate.convertAndSend("/topic/notificaciones/" + usuario.getId(), (Object) payload);
        }
    }

    private String nombrePlaza(OfertaEntidad oferta) {
        return Optional.ofNullable(oferta)
                .map(OfertaEntidad::getNombre)
                .orElse("Plaza de Servicio Social");
    }

    private String nombreEntidad(OfertaEntidad oferta) {
        return Optional.ofNullable(oferta)
                .map(OfertaEntidad::getEntidad)
                .map(Entidad::getNombre)
                .orElse("Entidad de Servicio Social");
    }

    private String nombreMunicipio(OfertaEntidad oferta) {
        return Optional.ofNullable(oferta)
                .map(OfertaEntidad::getEntidad)
                .map(Entidad::getMunicipio)
                .map(Municipio::getNombre)
                .orElse("N/A");
    }

    private String entidadIdDeActividad(ActividadEstudiante ae) {
        return Optional.ofNullable(ae.getActividad())
                .map(Actividad::getOfertaEntidad)
                .map(OfertaEntidad::getEntidad)
                .map(Entidad::getId)
                .map(UUID::toString)
                .orElse(null);
    }

    private void notificarPlazaAEstudiantes(
            List<Usuario> estudiantes,
            String plazaTitulo,
            String entidadNombre,
            String municipio,
            Integer cupos,
            String descripcion
    ) {
        for (Usuario est : estudiantes) {
            if (est.getCorreo() == null || est.getCorreo().isBlank()) {
                continue;
            }
            emailService.enviarNotificacionNuevaPlaza(
                    est.getCorreo(),
                    UserNameFormatter.format(est),
                    plazaTitulo,
                    entidadNombre,
                    municipio,
                    cupos,
                    descripcion
            );
        }
    }

    private void notificarCoordinadoresCertificado(
            List<String> correosCoordinadores,
            String nombreEstudiante,
            String evento,
            String generadoPor,
            String fechaActual
    ) {
        for (String emailCoord : correosCoordinadores) {
            emailService.enviarNotificacionCertificado(
                    emailCoord,
                    "Coordinador(a)",
                    nombreEstudiante,
                    evento,
                    generadoPor,
                    fechaActual
            );
        }
    }

    private List<String> obtenerCorreosCoordinadores() {
        try {
            return keycloak.realm(realm)
                    .roles()
                    .get("Coordinador")
                    .getUserMembers(0, Integer.MAX_VALUE)
                    .stream()
                    .map(UserRepresentation::getEmail)
                    .filter(email -> email != null && !email.isBlank())
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("[Notificaciones] Error al consultar coordinadores en Keycloak: {}", e.getMessage());
            return List.of();
        }
    }
}
