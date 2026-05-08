package com.mgj.servicio_social.model;

import com.mgj.servicio_social.model.enums.EstadoEntidad;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "ss_entidad_trazabilidad", schema = "ss")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EntidadTrazabilidad {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_entidad", nullable = false)
    private Entidad entidad;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_anterior")
    private EstadoEntidad estadoAnterior;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_nuevo", nullable = false)
    private EstadoEntidad estadoNuevo;

    @Column(name = "fecha_cambio", nullable = false)
    @Builder.Default
    private LocalDateTime fechaCambio = LocalDateTime.now();

    @Column(name = "cambiado_por")
    private String cambiadoPor;

    @Column(name = "observaciones", columnDefinition = "TEXT")
    private String observaciones;
}
