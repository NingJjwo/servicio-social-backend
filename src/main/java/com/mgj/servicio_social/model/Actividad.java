package com.mgj.servicio_social.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "ss_actividad", schema = "ss")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Actividad implements ModeloGenerico {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "titulo", nullable = false)
    private String titulo;

    @Column(name = "descripcion", columnDefinition = "TEXT", nullable = false)
    private String descripcion;

    @Column(name = "tipo", nullable = false)
    private String tipo;

    @Column(name = "valor_horas", nullable = false)
    private BigDecimal valorHoras;

    @Column(name = "hora_inicio", nullable = false)
    private LocalDateTime horaInicio;

    @Column(name = "hora_fin", nullable = false)
    private LocalDateTime horaFin;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_oferta_ent_ss", nullable = false)
    @ToString.Exclude
    private OfertaEntidad ofertaEntidad;

    @JsonIgnore
    @OneToMany(mappedBy = "actividad", cascade = CascadeType.ALL, orphanRemoval = true)
    @ToString.Exclude
    private List<ActividadEstudiante> actividadEstudiante;

    public boolean estaDentroDelHorario(LocalDateTime momento) {
        return !momento.isBefore(horaInicio) && !momento.isAfter(horaFin);
    }

    public void actualizar(String titulo, String descripcion, String tipo,
                           BigDecimal valorHoras, LocalDateTime horaInicio, LocalDateTime horaFin) {
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.tipo = tipo;
        this.valorHoras = valorHoras;
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
    }

    public boolean perteneceAEntidad(UUID entidadId) {
        return ofertaEntidad != null && ofertaEntidad.getEntidad() != null
                && entidadId != null && entidadId.equals(ofertaEntidad.getEntidad().getId());
    }
}
