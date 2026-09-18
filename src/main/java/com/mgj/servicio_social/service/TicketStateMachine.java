package com.mgj.servicio_social.service;

import com.mgj.servicio_social.model.Ticket;
import com.mgj.servicio_social.model.TicketInteraction;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.model.enums.TicketInteractionType;
import com.mgj.servicio_social.model.enums.TicketSatisfaction;
import com.mgj.servicio_social.model.enums.TicketState;
import com.mgj.servicio_social.repository.TicketInteractionRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class TicketStateMachine {

    private final TicketInteractionRepository interactionRepository;

    public void transition(Ticket ticket, Usuario author, TicketState newState, String previousState) {
        ticket.setState(newState);
        switch (newState) {
            case RESUELTO -> {
                ticket.setResolvedAt(LocalDateTime.now());
                ticket.setCloseDeadline(LocalDateTime.now().plusHours(48));
                addSystemInteraction(ticket, author,
                        "Ticket marcado como resuelto. Se solicita confirmación de satisfacción (48h).",
                        TicketInteractionType.CAMBIO_ESTADO);
            }
            case ESCALADO -> {
                ticket.setEscalatedToAdmin(true);
                addSystemInteraction(ticket, author,
                        "Ticket escalado automáticamente al administrador por alta prioridad.",
                        TicketInteractionType.ESCALACION);
            }
            default -> addSystemInteraction(ticket, author,
                    "Estado cambiado de " + previousState + " a " + newState,
                    TicketInteractionType.CAMBIO_ESTADO);
        }
    }

    public void close(Ticket ticket, Usuario author) {
        ticket.setState(TicketState.CERRADO);
        ticket.setSatisfaction(TicketSatisfaction.SATISFECHO);
        ticket.setCloseDeadline(null);
        addSystemInteraction(ticket, author,
                "El usuario confirmó estar satisfecho con la atención. Ticket cerrado.",
                TicketInteractionType.CAMBIO_ESTADO);
    }

    public void addInteraction(Ticket ticket, Usuario author, String message,
                                TicketInteractionType type, boolean isSystem) {
        TicketInteraction interaction = TicketInteraction.builder()
                .ticket(ticket)
                .author(author)
                .message(message)
                .type(type)
                .isSystem(isSystem)
                .createdAt(LocalDateTime.now())
                .build();
        interactionRepository.save(interaction);
    }

    private void addSystemInteraction(Ticket ticket, Usuario author, String message, TicketInteractionType type) {
        addInteraction(ticket, author, message, type, true);
    }
}
