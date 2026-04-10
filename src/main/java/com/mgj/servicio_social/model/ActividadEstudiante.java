package com.mgj.servicio_social.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.*;

@Entity
@Table(name = "ss_actividad_estudiante", schema = "ss")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActividadEstudiante {

    @EmbeddedId
    private ActividadEstudianteId id;

    @Column(name = "asistencia", nullable = false)
    private Boolean asistencia;

    @Column(name = "observacion")
    private String observacion;

    @Column(name = "archivo_evidencia")
    private String archivoEvidencia;

    @Column(name = "retroalimentacion_est", columnDefinition = "TEXT")
    private String retroalimentacionEst;

    @Column(name = "retroalimentacion_ent", columnDefinition = "TEXT")
    private String retroalimentacionEnt;

    @Column(name = "calificacion")
    private BigDecimal calificacion;

    @Column(name = "horas_validadas")
    private BigDecimal horasValidadas;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_actividad", insertable = false, updatable = false)
    @ToString.Exclude
    private Actividad actividad;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_estudiante", insertable = false, updatable = false)
    @ToString.Exclude
    private Usuario estudiante;
}
