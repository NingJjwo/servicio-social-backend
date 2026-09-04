package com.mgj.servicio_social.event.listener;

import com.mgj.servicio_social.event.BitacoraRechazadaEvent;
import com.mgj.servicio_social.event.CertificadoDisponibleEvent;
import com.mgj.servicio_social.event.NuevaEvidenciaActividadEvent;
import com.mgj.servicio_social.event.NuevaPlazaPublicadaEvent;
import com.mgj.servicio_social.event.PostulacionEstadoChangedEvent;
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
            String email = est.getCorreo();
            String nombre = UserNameFormatter.format(est);

            String plazaTitulo = post.getOfertaEntidad() != null ? post.getOfertaEntidad().getNombre() : "Plaza de Servicio Social";
            String entidadNombre = (post.getOfertaEntidad() != null && post.getOfertaEntidad().getEntidad() != null)
                    ? post.getOfertaEntidad().getEntidad().getNombre()
                    : "Entidad de Servicio Social";

            log.info("[Notificaciones] Notificando cambio de estado de postulación a estudiante={}", email);
            emailService.enviarNotificacionPostulacion(email, nombre, plazaTitulo, entidadNombre, event.isAceptada());

            if (est.getId() != null) {
                messagingTemplate.convertAndSend("/topic/notificaciones/" + est.getId(), (Object) Map.of(
                        "tipo", "POSTULACION_ESTADO",
                        "titulo", event.isAceptada() ? "¡Postulación Aceptada!" : "Postulación No Seleccionada",
                        "plaza", plazaTitulo,
                        "estado", event.isAceptada(),
                        "fecha", LocalDateTime.now().toString()
                ));
            }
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
            String email = est.getCorreo();
            String nombre = UserNameFormatter.format(est);
            String actividadTitulo = ae.getActividad() != null ? ae.getActividad().getTitulo() : "Bitácora / Evidencia";
            Object horas = ae.getActividad() != null ? ae.getActividad().getValorHoras() : 0;

            log.info("[Notificaciones] Notificando rechazo de bitácora a estudiante={}", email);
            emailService.enviarNotificacionBitacoraRechazada(email, nombre, actividadTitulo, horas, event.getMotivoRechazo());

            if (est.getId() != null) {
                messagingTemplate.convertAndSend("/topic/notificaciones/" + est.getId(), (Object) Map.of(
                        "tipo", "BITACORA_RECHAZADA",
                        "titulo", "Evidencia Observada",
                        "actividad", actividadTitulo,
                        "motivo", event.getMotivoRechazo() != null ? event.getMotivoRechazo() : "",
                        "fecha", LocalDateTime.now().toString()
                ));
            }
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
            String entidadNombre = oferta.getEntidad() != null ? oferta.getEntidad().getNombre() : "Entidad de Servicio Social";
            String municipio = (oferta.getEntidad() != null && oferta.getEntidad().getMunicipio() != null)
                    ? oferta.getEntidad().getMunicipio().getNombre() : "N/A";
            Integer cupos = oferta.getCupos() != null ? oferta.getCupos().intValue() : 0;
            String desc = oferta.getDescripcion();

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

            for (Usuario est : estudiantesActivos) {
                if (est.getCorreo() != null && !est.getCorreo().isBlank()) {
                    emailService.enviarNotificacionNuevaPlaza(
                            est.getCorreo(),
                            UserNameFormatter.format(est),
                            plazaTitulo,
                            entidadNombre,
                            municipio,
                            cupos,
                            desc
                    );
                }
            }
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

            String emailEstudiante = est.getCorreo();
            String nombreEstudiante = UserNameFormatter.format(est);
            String fechaActual = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));

            // Notificar al estudiante
            log.info("[Notificaciones] Notificando disponibilidad de certificado a estudiante={}", emailEstudiante);
            emailService.enviarNotificacionCertificado(
                    emailEstudiante,
                    nombreEstudiante,
                    nombreEstudiante,
                    event.getEvento(),
                    event.getGeneradoPor(),
                    fechaActual
            );

            if (est.getId() != null) {
                messagingTemplate.convertAndSend("/topic/notificaciones/" + est.getId(), (Object) Map.of(
                        "tipo", "CERTIFICADO_DISPONIBLE",
                        "titulo", "Certificado Disponible",
                        "evento", event.getEvento(),
                        "fecha", LocalDateTime.now().toString()
                ));
            }

            messagingTemplate.convertAndSend("/topic/notificaciones/coordinacion", (Object) Map.of(
                    "tipo", "CERTIFICADO_DISPONIBLE",
                    "titulo", "Certificado Estudiante Emitido/Validado",
                    "estudiante", nombreEstudiante,
                    "evento", event.getEvento(),
                    "fecha", LocalDateTime.now().toString()
            ));

            // Notificar a coordinadores por correo
            List<String> correosCoordinadores = obtenerCorreosCoordinadores();
            log.info("[Notificaciones] Notificando certificado a {} coordinador(es)", correosCoordinadores.size());

            for (String emailCoord : correosCoordinadores) {
                emailService.enviarNotificacionCertificado(
                        emailCoord,
                        "Coordinador(a)",
                        nombreEstudiante,
                        event.getEvento(),
                        event.getGeneradoPor(),
                        fechaActual
                );
            }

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
            String entidadId = (ae.getActividad() != null && ae.getActividad().getOfertaEntidad() != null && ae.getActividad().getOfertaEntidad().getEntidad() != null && ae.getActividad().getOfertaEntidad().getEntidad().getId() != null)
                    ? ae.getActividad().getOfertaEntidad().getEntidad().getId().toString()
                    : null;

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
