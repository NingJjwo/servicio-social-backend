package com.mgj.servicio_social.dto.ticket;

import java.util.UUID;

public record RespondTicketRequest(
        String message,
        String state,
        UUID assigneeId,
        String satisfaction
) {}
