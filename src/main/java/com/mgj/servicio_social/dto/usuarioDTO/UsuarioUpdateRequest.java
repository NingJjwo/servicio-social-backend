package com.mgj.servicio_social.dto.usuarioDTO;

import jakarta.validation.constraints.Size;

import java.util.Locale;
import java.util.UUID;

public record UsuarioUpdateRequest(
        @Size(max = 50, message = "La identificación no puede superar los 50 caracteres")
        String identificacion,
        UUID tipoIdentificacion,
        @Size(max = 100, message = "Los nombres no pueden superar los 100 caracteres")
        String nombres,
        @Size(max = 100, message = "Los apellidos no pueden superar los 100 caracteres")
        String apellidos,
        @Size(max = 100, message = "El correo no puede superar los 100 caracteres")
        String correo,
        @Size(max = 20, message = "El teléfono no puede superar los 20 caracteres")
        String telefono,
        @Size(max = 255, message = "La dirección no puede superar los 255 caracteres")
        String direccion,
        UUID entidadEducativa,
        UUID entidadSs,
        UUID grado,
        Boolean activo) {

    public String correoNormalizado() {
        return correo == null ? null : correo.trim().toLowerCase(Locale.ROOT);
    }
}
