package com.mgj.servicio_social.event.listener;

import com.mgj.servicio_social.event.TicketCreatedEvent;
import com.mgj.servicio_social.event.TicketUpdatedEvent;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.model.enums.TicketState;
import com.mgj.servicio_social.service.EmailService;
import com.mgj.servicio_social.util.UserNameFormatter;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class TicketEventListener {

    private final EmailService emailService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleTicketCreated(TicketCreatedEvent event) {
        String recipient = event.getTicket().getReporter().getCorreo();
        Map<String, Object> variables = Map.of(
                "name", fullName(event.getTicket().getReporter()),
                "number", event.getTicket().getTrackingNumber(),
                "type", event.getTicket().getProblemType(),
                "priority", event.getTicket().getPriority().name(),
                "time", event.getTicket().getEstimatedResponseTime() != null
                        ? event.getTicket().getEstimatedResponseTime() : "Próximamente"
        );
        emailService.sendEmail(recipient, "Ticket de Soporte Creado - " + event.getTicket().getTrackingNumber(),
                "ticket-creado", variables);

        if (event.getTicket().getState() == TicketState.ESCALADO) {
            notifyAdministrators(event.getTicket().getTrackingNumber(), event.getTicket().getProblemType());
        }
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleTicketUpdated(TicketUpdatedEvent event) {
        String newState = event.getTicket().getState().name();
        Map<String, Object> variables = Map.of(
                "name", fullName(event.getTicket().getReporter()),
                "number", event.getTicket().getTrackingNumber(),
                "state", newState,
                "message", event.getMessage() != null ? event.getMessage() : "Tu ticket ha sido actualizado."
        );
        emailService.sendEmail(event.getTicket().getReporter().getCorreo(),
                "Actualización de tu Ticket - " + event.getTicket().getTrackingNumber(),
                "ticket-actualizado", variables);

        if (event.getTicket().getState() != TicketState.RESUELTO) return;
        Map<String, Object> satisfactionVariables = Map.of(
                "name", fullName(event.getTicket().getReporter()),
                "number", event.getTicket().getTrackingNumber()
        );
        emailService.sendEmail(event.getTicket().getReporter().getCorreo(),
                "Confirma tu satisfacción - " + event.getTicket().getTrackingNumber(),
                "ticket-satisfaccion", satisfactionVariables);
    }

    private void notifyAdministrators(String number, String type) {
        emailService.sendEmail(
                System.getenv().getOrDefault("TICKET_ADMIN_EMAIL", "admin@serviciosocial.local"),
                "Ticket Escalado - " + number,
                "ticket-escalado",
                Map.of("number", number, "type", type));
    }

    private String fullName(Usuario usuario) {
        return UserNameFormatter.format(usuario);
    }
}
