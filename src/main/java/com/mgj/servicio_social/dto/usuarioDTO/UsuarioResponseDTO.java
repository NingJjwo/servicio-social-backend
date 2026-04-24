package com.mgj.servicio_social.dto.usuarioDTO;

public record UsuarioResponseDTO(
        String identificacion,
        String tipoIdentificacion,
        String nombres,
        String apellidos,
        String correo,
        String telefono,
        String direccion,
        String entidadEducativa,
        String entidadSs,
        String grado,
        Boolean activo) {
}
