package com.mgj.servicio_social.dto.usuarioDTO;

import java.util.List;
import jakarta.validation.constraints.NotEmpty;

public record RoleUpdateRequestDTO(
    @NotEmpty(message = "Debe proporcionar al menos un rol")
    List<String> roles
) {}
