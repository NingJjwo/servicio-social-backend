package com.mgj.servicio_social.dto.ticket;

import com.mgj.servicio_social.model.ModeloGenerico;
import lombok.Builder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Builder
public record TicketResponse(
        UUID id,
        String trackingNumber,
        String problemType,
        String description,
        String evidence,
        String priority,
        String state,
        UUID reporterId,
        String reporterName,
        UUID assigneeId,
        String assigneeName,
        String estimatedResponseTime,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime resolvedAt,
        LocalDateTime closeDeadline,
        String satisfaction,
        boolean escalatedToAdmin,
        List<TicketInteractionResponse> interactions) implements ModeloGenerico {}
