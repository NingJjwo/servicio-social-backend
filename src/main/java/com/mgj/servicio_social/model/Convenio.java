package com.mgj.servicio_social.model;

import com.mgj.servicio_social.model.enums.EstadoConvenio;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "ss_convenio", schema = "ss")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Convenio implements ModeloGenerico {

    @EmbeddedId
    private ConvenioId id;

    @Column(name = "contrato", nullable = false)
    private String contrato;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDate fechaInicio;

    @Column(name = "fecha_fin", nullable = false)
    private LocalDate fechaFin;

    @Column(name = "activo", nullable = false)
    @Builder.Default
    private Boolean activo = true;

    @Column(name = "url_documento")
    private String urlDocumento;

    @Column(name = "responsable")
    private String responsable;

    @Column(name = "correo_responsable")
    private String correoResponsable;

    @Column(name = "telefono_responsable")
    private String telefonoResponsable;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ent_edu", insertable = false, updatable = false)
    @ToString.Exclude
    private Entidad entidadEducativa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ent_ss", insertable = false, updatable = false)
    @ToString.Exclude
    private Entidad entidadSs;

    public void expire() {
        this.activo = false;
    }

    public boolean overlapsWith(UUID eduEntityId, LocalDate start, LocalDate end) {
        return id.getIdEntEdu().equals(eduEntityId)
                && !fechaInicio.isAfter(end)
                && !fechaFin.isBefore(start);
    }

    public void applyUpdate(String contrato, LocalDate fechaInicio, LocalDate fechaFin,
                            String urlDocumento, String responsable,
                            String correoResponsable, String telefonoResponsable) {
        if (contrato != null && !contrato.isBlank()) {
            this.contrato = contrato.trim();
        }
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        if (urlDocumento != null && !urlDocumento.isBlank()) {
            this.urlDocumento = urlDocumento;
        }
        this.responsable = responsable;
        this.correoResponsable = correoResponsable;
        this.telefonoResponsable = telefonoResponsable;
    }

    public boolean esActivo() {
        return Boolean.TRUE.equals(activo);
    }

    public EstadoConvenio calcularEstado(LocalDate hoy, int diasAvisoRenovacion) {
        if (fechaFin.isBefore(hoy)) {
            return EstadoConvenio.VENCIDO;
        }
        if (fechaFin.isBefore(hoy.plusDays(diasAvisoRenovacion))) {
            return EstadoConvenio.POR_RENOVAR;
        }
        return EstadoConvenio.ACTIVO;
    }
}

