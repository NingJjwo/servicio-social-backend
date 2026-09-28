package com.mgj.servicio_social.dto.anuncio;

import com.mgj.servicio_social.model.enums.Audiencia;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record AnuncioRequest(
        @NotBlank(message = "El título es obligatorio")
        @Size(max = 150, message = "El título no puede superar los 150 caracteres")
        String titulo,

        @NotBlank(message = "El contenido es obligatorio")
        @Size(max = 2000, message = "El contenido no puede superar los 2000 caracteres")
        String contenido,

        LocalDateTime fechaPublicacion,
        LocalDateTime fechaExpiracion,
        boolean urgente,
        Audiencia audiencia) {

    @AssertTrue(message = "La fecha de expiración debe ser posterior a la fecha de publicación")
    public boolean isVigenciaValida() {
        if (fechaPublicacion == null || fechaExpiracion == null) {
            return true;
        }
        return fechaExpiracion.isAfter(fechaPublicacion);
    }
}
