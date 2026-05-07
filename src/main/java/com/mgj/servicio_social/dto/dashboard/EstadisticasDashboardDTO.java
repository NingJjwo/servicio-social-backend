package com.mgj.servicio_social.dto.dashboard;

import com.mgj.servicio_social.model.ModeloGenerico;
import lombok.Builder;
import java.util.List;

@Builder
public record EstadisticasDashboardDTO(
        List<EvolucionMensual> evolucionMensual,
        List<CumplimientoPorGrado> cumplimientoPorGrado,
        List<TopEntidad> topEntidades) implements ModeloGenerico {

    public record EvolucionMensual(String mes, double horas) {}
    public record CumplimientoPorGrado(String grado, int porcentaje) {}
    public record TopEntidad(String nombre, double horas, long estudiantes) {}
}
