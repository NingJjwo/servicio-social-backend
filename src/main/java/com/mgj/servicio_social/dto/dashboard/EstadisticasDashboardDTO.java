package com.mgj.servicio_social.dto.dashboard;

import lombok.*;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EstadisticasDashboardDTO {
    private List<EvolucionMensual> evolucionMensual;
    private List<CumplimientoPorGrado> cumplimientoPorGrado;
    private List<TopEntidad> topEntidades;

    @Data
    @AllArgsConstructor
    public static class EvolucionMensual {
        private String mes;
        private Double horas;
    }

    @Data
    @AllArgsConstructor
    public static class CumplimientoPorGrado {
        private String grado;
        private Integer porcentaje;
    }

    @Data
    @AllArgsConstructor
    public static class TopEntidad {
        private String nombre;
        private Double horas;
        private Long estudiantes;
    }
}
