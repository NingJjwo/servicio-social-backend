package com.mgj.servicio_social.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "ss_oferta_entidad", schema = "ss")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OfertaEntidad implements ModeloGenerico {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnore
    @JoinColumn(name = "id_ent_ss", nullable = false)
    private Entidad entidad;

    @Column(name = "nombre", nullable = false)
    private String nombre;

    @Column(name = "descripcion", columnDefinition = "TEXT", nullable = false)
    private String descripcion;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDateTime fechaInicio;

    @Column(name = "fecha_fin", nullable = false)
    private LocalDateTime fechaFin;

    @Column(name = "cupos", nullable = false)
    private Integer cupos;

    @Column(name = "horario", columnDefinition = "TEXT")
    private String horario;

    @Column(name = "requisitos", columnDefinition = "TEXT")
    private String requisitos;

    @Column(name = "estado", nullable = false, columnDefinition = "varchar(255) default 'PENDIENTE'")
    @Builder.Default
    private String estado = "PENDIENTE";

    public boolean descontarCupo() {
        if (cupos == null || cupos <= 0) {
            return false;
        }
        this.cupos = cupos - 1;
        if (this.cupos == 0) {
            this.estado = "SIN_CUPOS";
        }
        return true;
    }
}
