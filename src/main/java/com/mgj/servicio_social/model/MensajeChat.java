package com.mgj.servicio_social.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.sql.Timestamp;
import java.util.UUID;

@Entity
@Table(name = "ss_mensajes_chat", schema = "ss", indexes = {
        @Index(name = "idx_mensajes_no_leidos", columnList = "leido"),
        @Index(name = "idx_mensajes_sala_fecha", columnList = "sala_id, fecha_creacion")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MensajeChat {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnore
    @JoinColumn(name = "sala_id", nullable = false)
    @ToString.Exclude
    private SalaDeChat sala;

    @Column(name = "enviado_por_id", nullable = false)
    private UUID enviadoPorId;

    @Column(name = "es_estudiante", nullable = false)
    private Boolean esEstudiante;

    @Column(name = "contenido", columnDefinition = "TEXT")
    private String contenido;

    @Column(name = "archivo", length = 255)
    private String archivo;

    @Column(name = "leido", nullable = false)
    @Builder.Default
    private Boolean leido = false;

    @Column(name = "fecha_creacion", nullable = false)
    private Timestamp fechaCreacion;
    
    @PrePersist
    protected void onCreate() {
        if (fechaCreacion == null) {
            fechaCreacion = new Timestamp(System.currentTimeMillis());
        }
        if (leido == null) {
            leido = false;
        }
    }
}
