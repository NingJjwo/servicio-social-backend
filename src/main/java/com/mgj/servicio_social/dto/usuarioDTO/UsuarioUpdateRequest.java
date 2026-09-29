package com.mgj.servicio_social.dto.usuarioDTO;

import com.mgj.servicio_social.util.EmailNormalizer;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record UsuarioUpdateRequest(
        @NotNull(message = "La identificación es obligatoria")
        @Size(max = 50, message = "La identificación no puede superar los 50 caracteres")
        String identificacion,
        @NotNull(message = "El tipo de identificación es obligatorio")
        UUID tipoIdentificacion,
        @NotNull(message = "Los nombres son obligatorios")
        @Size(max = 100, message = "Los nombres no pueden superar los 100 caracteres")
        String nombres,
        @NotNull(message = "Los apellidos son obligatorios")
        @Size(max = 100, message = "Los apellidos no pueden superar los 100 caracteres")
        String apellidos,
        @NotNull(message = "El correo es obligatorio")
        @Size(max = 100, message = "El correo no puede superar los 100 caracteres")
        String correo,
        @NotNull(message = "El teléfono es obligatorio")
        @Size(max = 20, message = "El teléfono no puede superar los 20 caracteres")
        String telefono,
        @NotNull(message = "La dirección es obligatoria")
        @Size(max = 255, message = "La dirección no puede superar los 255 caracteres")
        String direccion,
        UUID entidadEducativa,
        UUID entidadSs,
        UUID grado,
        @NotNull(message = "El estado activo es obligatorio")
        Boolean activo) {

    public String correoNormalizado() {
        return EmailNormalizer.normalize(correo);
    }
}
