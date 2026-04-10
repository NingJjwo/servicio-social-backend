package com.mgj.servicio_social.dto.dashboard;

import lombok.*;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DetalleEstudianteDTO {
    private Perfil perfil;
    private EntidadInfo entidad;
    private List<BitacoraItem> bitacoraReciente;

    @Data
    @AllArgsConstructor
    public static class Perfil {
        private String identificacion;
        private String correo;
        private String telefono;
    }

    @Data
    @AllArgsConstructor
    public static class EntidadInfo {
        private String nombre;
        private String tutor;
    }

    @Data
    @AllArgsConstructor
    public static class BitacoraItem {
        private String fecha;
        private String actividad;
        private Double horas;
        private String estado;
    }
}
