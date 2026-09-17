package com.mgj.servicio_social.dto.usuarioDTO;

import java.util.UUID;

public record UsuarioUpdateRequest(
                String identificacion,
                UUID tipoIdentificacion,
                String nombres,
                String apellidos,
                String correo,
                String telefono,
                String direccion,
                UUID entidadEducativa,
                UUID entidadSs,
                UUID grado,
                Boolean activo) {
}