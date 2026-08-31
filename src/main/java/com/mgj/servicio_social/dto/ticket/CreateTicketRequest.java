package com.mgj.servicio_social.dto.ticket;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateTicketRequest(
        @NotBlank @Size(max = 255) String problemType,
        @NotBlank @Size(max = 4000) String description,
        String evidence,
        @NotNull String priority
) {}
