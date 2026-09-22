package com.mgj.servicio_social.event.listener;

import com.mgj.servicio_social.event.EntidadStatusChangedEvent;
import com.mgj.servicio_social.service.EmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class EntidadEventListener {

    private final EmailService emailService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleEntidadStatusChanged(EntidadStatusChangedEvent event) {
        String subject = "Actualización de Estado - " + event.getEntidad().getNombre();
        String estado = event.getEntidad().getEstado().name();
        
        Map<String, Object> variables = Map.of(
            "nombre", event.getEntidad().getNombre(),
            "estado", estado,
            "motivo", event.getMotivo() != null ? event.getMotivo() : "N/A",
            "audit", event.getCambiadoPor()
        );

        emailService.sendEmail(event.getEntidad().getNit() + "@test.com", subject, "entity-status", variables);
    }
}
