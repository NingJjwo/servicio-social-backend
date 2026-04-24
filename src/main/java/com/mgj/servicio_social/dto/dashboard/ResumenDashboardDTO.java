package com.mgj.servicio_social.dto.dashboard;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResumenDashboardDTO {
    private Long totalEstudiantes;
    private Long completados;
    private Long enProceso;
    private Long sinIniciar;
    private Double porcentajeCumplimientoGlobal;
}
