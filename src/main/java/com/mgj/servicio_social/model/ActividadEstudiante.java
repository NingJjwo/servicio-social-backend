package com.mgj.servicio_social.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.UUID;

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
    private UUID id;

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

    public void registrarAsistencia(Boolean asistencia) {
        this.asistencia = asistencia;
    }

    public boolean validarHoras() {
        if (!Boolean.TRUE.equals(this.asistencia)) {
            return false;
        }
        if (this.actividad != null) {
            this.horasValidadas = this.actividad.getValorHoras();
        }
        return true;
    }
}
