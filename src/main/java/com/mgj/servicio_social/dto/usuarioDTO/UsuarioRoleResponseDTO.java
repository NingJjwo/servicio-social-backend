package com.mgj.servicio_social.dto.usuarioDTO;

import com.mgj.servicio_social.model.ModeloGenerico;

import java.util.List;
import java.util.UUID;

public record UsuarioRoleResponseDTO(
    UUID id,
    String correo,
    String nombres,
    String apellidos,
    List<String> roles,
    Boolean activo
) implements ModeloGenerico {}
