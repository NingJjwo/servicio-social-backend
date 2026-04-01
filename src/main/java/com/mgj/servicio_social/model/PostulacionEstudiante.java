package com.mgj.servicio_social.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "ss_postulacion_estudiante", schema = "ss")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PostulacionEstudiante {

    @EmbeddedId
    private PostulacionEstudianteId id;

    @Column(name = "estado", nullable = false)
    private Boolean estado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_estudiante", insertable = false, updatable = false)
    @ToString.Exclude
    private Usuario estudiante;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_oferta_ent_ss", insertable = false, updatable = false)
    @ToString.Exclude
    private OfertaEntidad ofertaEntidad;
}
