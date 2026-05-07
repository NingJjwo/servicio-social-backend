package com.mgj.servicio_social.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "ss_actividad_estudiante", schema = "ss")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActividadEstudiante implements ModeloGenerico {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private java.util.UUID id;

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

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_actividad", nullable = false)
    @ToString.Exclude
    private Actividad actividad;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_estudiante", nullable = false)
    @ToString.Exclude
    private Usuario estudiante;
}
