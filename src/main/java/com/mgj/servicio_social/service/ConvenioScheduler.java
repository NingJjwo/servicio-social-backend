package com.mgj.servicio_social.service;

import com.mgj.servicio_social.model.Convenio;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class ConvenioScheduler {

    private final ConvenioService convenioService;
    private final EmailService emailService;
    private final Keycloak keycloak;

    @Value("${keycloak.realm}")
    private String realm;

    @Scheduled(cron = "0 0 6 * * *")
    public void ejecutarRevisionDiariaConvenios() {
        log.info("[Convenios] Iniciando revisión diaria de convenios...");
        notificarConveniosPorVencer();
        vencerConveniosExpirados();
        log.info("[Convenios] Revisión diaria completada.");
    }

    private void notificarConveniosPorVencer() {
        List<Convenio> porVencer = convenioService.findPorVencerEnDias(ConvenioService.RENEWAL_NOTICE_DAYS);
        if (porVencer.isEmpty()) {
            log.info("[Convenios] Sin convenios próximos a vencer en {} días.", ConvenioService.RENEWAL_NOTICE_DAYS);
            return;
        }

        log.info("[Convenios] {} convenio(s) por vencer. Notificando coordinadores...", porVencer.size());
        List<String> correosCoordinadores = obtenerCorreosCoordinadores();

        if (correosCoordinadores.isEmpty()) {
            log.warn("[Convenios] No se encontraron coordinadores activos en Keycloak.");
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
                "[ALERTA] Convenio por vencer: " + nombreEntidad,
                "convenio-vencimiento",
                variables
        );
    }

    private void vencerConveniosExpirados() {
        List<Convenio> vencidos = convenioService.findVencidosSinDesactivar();
        if (vencidos.isEmpty()) {
            log.info("[Convenios] Sin convenios vencidos pendientes de desactivar.");
            return;
        }

        log.info("[Convenios] Desactivando {} convenio(s) vencido(s)...", vencidos.size());
        vencidos.forEach(convenioService::vencerConvenio);
    }

    private List<String> obtenerCorreosCoordinadores() {
        try {
            return keycloak.realm(realm)
                    .roles()
                    .get("Coordinador")
                    .getUserMembers(0, Integer.MAX_VALUE)
                    .stream()
                    .map(UserRepresentation::getEmail)
                    .filter(this::tieneEmailValido)
                    .toList();
        } catch (Exception e) {
            log.error("[Convenios] Error al consultar coordinadores en Keycloak: {}", e.getMessage());
            throw new RuntimeException("No se pudieron consultar los coordinadores en Keycloak", e);
        }
    }

    private boolean tieneEmailValido(String email) {
        return email != null && !email.isBlank();
    }
}
