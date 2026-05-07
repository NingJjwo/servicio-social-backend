package com.mgj.servicio_social.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalTime;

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
    private LocalTime fechaInicio;

    @Column(name = "fecha_fin", nullable = false)
    private LocalTime fechaFin;

    @Column(name = "activo", nullable = false)
    private Boolean activo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ent_edu", insertable = false, updatable = false)
    @ToString.Exclude
    private Entidad entidadEducativa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ent_ss", insertable = false, updatable = false)
    @ToString.Exclude
    private Entidad entidadSs;
}
