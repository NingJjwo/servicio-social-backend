package com.mgj.servicio_social.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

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

    /** URL local al documento PDF firmado del convenio (CI-2) */
    @Column(name = "url_documento")
    private String urlDocumento;

    /** Responsable del convenio en la entidad receptora (CI-5) */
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
}
