package com.mgj.servicio_social.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;
import java.util.UUID;

@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ActividadEstudianteId implements Serializable {

    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "id_actividad", nullable = false)
    private UUID idActividad;

    @Column(name = "id_estudiante", nullable = false)
    private UUID idEstudiante;
}
