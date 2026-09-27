package com.mgj.servicio_social.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.mgj.servicio_social.model.enums.TicketPriority;
import com.mgj.servicio_social.model.enums.TicketSatisfaction;
import com.mgj.servicio_social.model.enums.TicketState;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "ss_ticket", schema = "ss")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "numero_seguimiento", nullable = false, unique = true, length = 30)
    private String trackingNumber;

    @Column(name = "tipo_problema", nullable = false)
    private String problemType;

    @Column(name = "descripcion", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "evidencia")
    private String evidence;

    @Enumerated(EnumType.STRING)
    @Column(name = "prioridad", nullable = false)
    @Builder.Default
    private TicketPriority priority = TicketPriority.MEDIA;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false)
    @Builder.Default
    private TicketState state = TicketState.ABIERTO;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario", nullable = false)
    @ToString.Exclude
    private Usuario reporter;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_tecnico", nullable = true)
    @ToString.Exclude
    private Usuario assignee;

    @Column(name = "tiempo_respuesta_estimado")
    private String estimatedResponseTime;

    @Column(name = "fecha_creacion", nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "fecha_actualizacion")
    private LocalDateTime updatedAt;

    @Column(name = "fecha_resolucion")
    private LocalDateTime resolvedAt;

    @Column(name = "fecha_cierre_limite")
    private LocalDateTime closeDeadline;

    @Enumerated(EnumType.STRING)
    @Column(name = "satisfaccion", nullable = false)
    @Builder.Default
    private TicketSatisfaction satisfaction = TicketSatisfaction.SIN_RESPONDER;

    @Column(name = "escalado_admin", nullable = false)
    @Builder.Default
    private Boolean escalatedToAdmin = false;

    @JsonIgnore
    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true)
    @ToString.Exclude
    private List<TicketInteraction> interactions = new ArrayList<>();

    public boolean estaCerrado() {
        return state == TicketState.CERRADO;
    }

    public boolean estaEnEstado(TicketState estado) {
        return state == estado;
    }
}
