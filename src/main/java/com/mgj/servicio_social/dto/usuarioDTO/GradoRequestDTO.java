package com.mgj.servicio_social.dto.usuarioDTO;

import jakarta.validation.constraints.NotBlank;

public record GradoRequestDTO(

        @NotBlank(message = "El nombre del grado es obligatorio") String nombre

) {
}
