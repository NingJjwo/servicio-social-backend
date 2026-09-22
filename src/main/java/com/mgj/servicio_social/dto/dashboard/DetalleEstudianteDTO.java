package com.mgj.servicio_social.dto.dashboard;

import com.mgj.servicio_social.model.ModeloGenerico;
import lombok.Builder;
import java.util.List;

@Builder
public record DetalleEstudianteDTO(
        Perfil perfil,
        EntidadInfo entidad,
        List<BitacoraItem> bitacoraReciente) implements ModeloGenerico {

    public record Perfil(String identificacion, String correo, String telefono) {}
    public record EntidadInfo(String nombre, String estado) {}
    public record BitacoraItem(String fecha, String actividad, double horas, String estado) {}
}
