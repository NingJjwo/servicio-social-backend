package com.mgj.servicio_social.dto.anuncio;

import com.mgj.servicio_social.model.enums.Audiencia;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record AnuncioRequest(
        @NotBlank(message = "El título es obligatorio") String titulo,

        @NotBlank(message = "El contenido es obligatorio") String contenido,

        LocalDateTime fechaPublicacion,
        LocalDateTime fechaExpiracion,
        boolean urgente,
        Audiencia audiencia) {
}
