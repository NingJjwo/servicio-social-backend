package com.mgj.servicio_social.dto.usuarioDTO;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record RoleUpdateRequestDTO(
    @NotEmpty(message = "Debe proporcionar al menos un rol")
    List<String> roles
) {}
