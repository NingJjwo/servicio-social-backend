package com.mgj.servicio_social.dto.usuarioDTO;

import com.mgj.servicio_social.model.ModeloGenerico;
import java.util.UUID;

public record UsuarioResponseDTO(
                String identificacion,
                String tipoIdentificacion,
                String nombres,
                String apellidos,
                String correo,
                String telefono,
                String direccion,
                UUID entidadEducativa,
                String nombreEntidadEdu,
                String entidadSs,
                UUID idEntidadSs,
                String grado,
                Boolean activo) implements ModeloGenerico {
}
