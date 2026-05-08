package com.mgj.servicio_social.service;

import com.mgj.servicio_social.model.Convenio;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Scheduler para HUSSO-03:
 *  - CI-3: Alerta de renovación 30 días antes del vencimiento (correo al coordinador)
 *  - CI-4: Desactivación automática de convenios vencidos y sus plazas
 */
@Component
@RequiredArgsConstructor
public class ConvenioScheduler {

    private static final Logger log = LoggerFactory.getLogger(ConvenioScheduler.class);

    private final ConvenioService convenioService;
    private final EmailService emailService;
    private final Keycloak keycloak;

    @Value("${keycloak.realm}")
    private String realm;

    /**
     * Ejecuta diariamente a las 6 AM.
     * CI-3: busca convenios a 30 días de vencer y notifica a los coordinadores.
     * CI-4: vence convenios expirados y suspende sus plazas.
     */
    @Scheduled(cron = "0 0 6 * * *")
    public void ejecutarRevisionDiariaConvenios() {
        log.info("[HUSSO-03] Iniciando revisión diaria de convenios...");
        notificarConveniosPorVencer();
        vencerConveniosExpirados();
        log.info("[HUSSO-03] Revisión diaria completada.");
    }

    // ── CI-3: Alerta de renovación ───────────────────────────────────────────

    private void notificarConveniosPorVencer() {
        List<Convenio> porVencer = convenioService.findPorVencerEnDias(30);
        if (porVencer.isEmpty()) {
            log.info("[HUSSO-03-CI3] Sin convenios próximos a vencer en 30 días.");
            return;
        }

        log.info("[HUSSO-03-CI3] {} convenio(s) por vencer. Notificando coordinadores...", porVencer.size());
        List<String> correosCoordinadores = obtenerCorreosCoordinadores();

        if (correosCoordinadores.isEmpty()) {
            log.warn("[HUSSO-03-CI3] No se encontraron coordinadores activos en Keycloak.");
            return;
        }

        correosCoordinadores.forEach(correo ->
                porVencer.forEach(convenio -> enviarAlertaRenovacion(correo, convenio))
        );
    }

    private void enviarAlertaRenovacion(String correo, Convenio convenio) {
        String nombreEntidad = convenio.getEntidadSs() != null
                ? convenio.getEntidadSs().getNombre() : convenio.getContrato();

        Map<String, Object> variables = Map.of(
                "nombreEntidad", nombreEntidad,
                "contrato", convenio.getContrato(),
                "fechaVencimiento", convenio.getFechaFin().toString(),
                "responsable", convenio.getResponsable() != null ? convenio.getResponsable() : "No registrado"
        );

        emailService.sendEmail(
                correo,
                "⚠️ Convenio por vencer: " + nombreEntidad,
                "convenio-vencimiento",
                variables
        );
    }

    // ── CI-4: Desactivación automática ──────────────────────────────────────

    private void vencerConveniosExpirados() {
        List<Convenio> vencidos = convenioService.findVencidosSinDesactivar();
        if (vencidos.isEmpty()) {
            log.info("[HUSSO-03-CI4] Sin convenios vencidos pendientes de desactivar.");
            return;
        }

        log.info("[HUSSO-03-CI4] Desactivando {} convenio(s) vencido(s)...", vencidos.size());
        vencidos.forEach(convenioService::vencerConvenio);
    }

    // ── Keycloak: obtener coordinadores por rol ──────────────────────────────

    /**
     * Obtiene los emails de todos los usuarios con rol "Coordinador" en Keycloak.
     * Reutiliza el cliente Keycloak ya configurado (KeycloakAdminConfig).
     */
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
            log.error("[HUSSO-03-CI3] Error al consultar coordinadores en Keycloak: {}", e.getMessage());
            return List.of();
        }
    }
}
