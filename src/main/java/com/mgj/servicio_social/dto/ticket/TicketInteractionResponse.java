package com.mgj.servicio_social.dto.ticket;

import com.mgj.servicio_social.model.ModeloGenerico;
import lombok.Builder;

import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record TicketInteractionResponse(
        UUID id,
        UUID authorId,
        String authorName,
        String message,
        String type,
        boolean isSystem,
        LocalDateTime createdAt) implements ModeloGenerico {}
