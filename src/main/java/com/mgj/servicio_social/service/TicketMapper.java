package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.ticket.TicketInteractionResponse;
import com.mgj.servicio_social.dto.ticket.TicketResponse;
import com.mgj.servicio_social.model.Ticket;
import com.mgj.servicio_social.model.TicketInteraction;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.TicketInteractionRepository;
import com.mgj.servicio_social.util.UserNameFormatter;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

@Component
@RequiredArgsConstructor
public class TicketMapper {

        private final TicketInteractionRepository interactionRepository;

    public TicketResponse toResponse(Ticket ticket) {
        List<TicketInteractionResponse> interactions = interactionRepository
                .findByTicket_IdOrderByCreatedAtAsc(ticket.getId())
                .stream()
                .map(this::toInteractionResponse)
                .toList();
        return buildResponse(ticket, interactions);
    }

    public TicketResponse toResponse(Ticket ticket, List<TicketInteraction> interactions) {
        List<TicketInteractionResponse> interactionResponses = interactions.stream()
                .map(this::toInteractionResponse)
                .toList();
        return buildResponse(ticket, interactionResponses);
    }

    private TicketResponse buildResponse(Ticket ticket, List<TicketInteractionResponse> interactions) {
        return TicketResponse.builder()
                                .id(ticket.getId())
                                .trackingNumber(ticket.getTrackingNumber())
                                .problemType(ticket.getProblemType())
                                .description(ticket.getDescription())
                                .evidence(ticket.getEvidence())
                                .priority(ticket.getPriority().name())
                                .state(ticket.getState().name())
                                .reporterId(ticket.getReporter().getId())
                                .reporterName(UserNameFormatter.format(ticket.getReporter()))
                                .assigneeId(mapUsuario(ticket.getAssignee(), Usuario::getId, null))
                                .assigneeName(mapUsuario(ticket.getAssignee(), UserNameFormatter::format, null))
                                .estimatedResponseTime(ticket.getEstimatedResponseTime())
                                .createdAt(ticket.getCreatedAt())
                                .updatedAt(ticket.getUpdatedAt())
                                .resolvedAt(ticket.getResolvedAt())
                                .closeDeadline(ticket.getCloseDeadline())
                                .satisfaction(ticket.getSatisfaction().name())
                                .escalatedToAdmin(Boolean.TRUE.equals(ticket.getEscalatedToAdmin()))
                                .interactions(interactions)
                                .build();
        }

        private TicketInteractionResponse toInteractionResponse(TicketInteraction interaction) {
                return TicketInteractionResponse.builder()
                                .id(interaction.getId())
                                .authorId(mapUsuario(interaction.getAuthor(), Usuario::getId, null))
                                .authorName(mapUsuario(interaction.getAuthor(), UserNameFormatter::format, "Sistema"))
                                .message(interaction.getMessage())
                                .type(interaction.getType().name())
                                .isSystem(Boolean.TRUE.equals(interaction.getIsSystem()))
                                .createdAt(interaction.getCreatedAt())
                                .build();
        }

        private <T> T mapUsuario(Usuario usuario, Function<Usuario, T> mapper, T defaultValue) {
                return Optional.ofNullable(usuario).map(mapper).orElse(defaultValue);
        }
}
