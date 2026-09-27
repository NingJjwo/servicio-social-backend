package com.mgj.servicio_social.dto.tipoIdentificacion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TipoIdentificacionRequest(
        @NotBlank(message = "El tipo de identificación es obligatorio")
        @Size(max = 255, message = "El tipo de identificación no puede superar los 255 caracteres")
        String tipo) {
}
