package com.mgj.servicio_social.dto.usuarioDTO;

import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.model.Usuario;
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

        public static UsuarioResponseDTO from(Usuario usuario) {
                return new UsuarioResponseDTO(
                                usuario.getIdentificacion(),
                                usuario.getTipoIdentificacion() != null ? usuario.getTipoIdentificacion().getTipo() : null,
                                usuario.getNombres(),
                                usuario.getApellidos(),
                                usuario.getCorreo(),
                                usuario.getTelefono(),
                                usuario.getDireccion(),
                                usuario.getEntidadEducativa() != null ? usuario.getEntidadEducativa().getId() : null,
                                usuario.getEntidadEducativa() != null ? usuario.getEntidadEducativa().getNombre() : null,
                                usuario.getEntidadSs() != null ? usuario.getEntidadSs().getNombre() : null,
                                usuario.getEntidadSs() != null ? usuario.getEntidadSs().getId() : null,
                                usuario.getGrado() != null ? usuario.getGrado().getNombre() : null,
                                usuario.getActivo());
        }
}