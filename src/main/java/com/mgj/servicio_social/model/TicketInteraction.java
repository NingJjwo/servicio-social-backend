package com.mgj.servicio_social.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.mgj.servicio_social.model.enums.TicketInteractionType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "ss_ticket_interaccion", schema = "ss")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TicketInteraction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ticket", nullable = false)
    @ToString.Exclude
    private Ticket ticket;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_autor", nullable = false)
    @ToString.Exclude
    private Usuario author;

    @Column(name = "mensaje", columnDefinition = "TEXT")
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 30)
    @Builder.Default
    private TicketInteractionType type = TicketInteractionType.COMENTARIO;

    @Column(name = "es_sistema", nullable = false)
    @Builder.Default
    private Boolean isSystem = false;

    @Column(name = "fecha", nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
