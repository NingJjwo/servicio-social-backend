package com.mgj.servicio_social.model;

import com.mgj.servicio_social.model.enums.EstadoPostulacion;
import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.*;
import lombok.*;

import java.sql.Timestamp;
import java.util.UUID;

@Entity
@Table(name = "ss_postulacion_estudiante", schema = "ss")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PostulacionEstudiante {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "estado", nullable = false)
    private Boolean estado;

    @Column(name = "fecha_aceptado", nullable = true)
    private Timestamp fechaAceptado;

    @Column(name = "rechazado", nullable = false)
    private Boolean rechazado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnore
    @JoinColumn(name = "id_estudiante", nullable = false)
    @ToString.Exclude
    private Usuario estudiante;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnore
    @JoinColumn(name = "id_oferta_ent_ss", nullable = false)
    @ToString.Exclude
    private OfertaEntidad ofertaEntidad;

    public boolean esAceptada() {
        return estadoActual() == EstadoPostulacion.ACEPTADA;
    }

    public boolean esAceptadaOFinalizada() {
        EstadoPostulacion actual = estadoActual();
        return actual == EstadoPostulacion.ACEPTADA || actual == EstadoPostulacion.FINALIZADA;
    }

    public boolean esPendiente() {
        return estadoActual() == EstadoPostulacion.PENDIENTE;
    }

    public boolean esFinalizada() {
        return estadoActual() == EstadoPostulacion.FINALIZADA;
    }

    public boolean esRechazada() {
        return estadoActual() == EstadoPostulacion.RECHAZADA;
    }

    public Entidad entidadAsignada() {
        return ofertaEntidad != null ? ofertaEntidad.getEntidad() : null;
    }

    public String nombreOferta() {
        return ofertaEntidad != null ? ofertaEntidad.getNombre() : null;
    }

    public EstadoPostulacion estadoActual() {
        boolean estaAceptada = (estado != null && estado) || fechaAceptado != null;
        boolean estaInactiva = estado != null && !estado;

        if (rechazado != null && rechazado) {
            return EstadoPostulacion.RECHAZADA;
        }
        if (estaAceptada && estaInactiva) {
            return EstadoPostulacion.FINALIZADA;
        }
        if (estaAceptada) {
            return EstadoPostulacion.ACEPTADA;
        }
        return EstadoPostulacion.PENDIENTE;
    }

    public boolean esVigenteParaOferta(UUID ofertaId) {
        return !esRechazada() && ofertaEntidad != null && ofertaId.equals(ofertaEntidad.getId());
    }

    public void rechazar() {
        this.rechazado = true;
        this.estado = false;
    }

    public void finalizar() {
        this.estado = false;
    }

    public void aceptar() {
        this.estado = true;
        this.rechazado = false;
        this.fechaAceptado = new Timestamp(System.currentTimeMillis());
    }
}
