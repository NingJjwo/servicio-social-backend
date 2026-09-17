package com.mgj.servicio_social.dto.dashboard;

import com.mgj.servicio_social.model.ModeloGenerico;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SeguimientoEstudianteDTO implements ModeloGenerico {
    private UUID estudianteId;
    private String nombre;
    private String grado;
    private String entidadNombre;
    private Double horasValidadas;
    private Double horasTotales;
    private Double porcentajeProgreso;
    private String estado;
    private Boolean alertaCritica;
    private Boolean validado;
    private LocalDateTime ultimaActividad;
}
