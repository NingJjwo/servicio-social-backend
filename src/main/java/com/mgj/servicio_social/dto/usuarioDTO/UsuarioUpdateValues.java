package com.mgj.servicio_social.dto.usuarioDTO;

import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.Grado;
import com.mgj.servicio_social.model.TipoIdentificacion;

public record UsuarioUpdateValues(
        String identificacion,
        TipoIdentificacion tipoIdentificacion,
        String nombres,
        String apellidos,
        String correo,
        String telefono,
        String direccion,
        Entidad entidadEducativa,
        Entidad entidadSs,
        Grado grado,
        Boolean activo) {
}