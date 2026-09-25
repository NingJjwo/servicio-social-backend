package com.mgj.servicio_social.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.sql.Timestamp;
import java.util.UUID;

@Entity
@Table(name = "ss_sala_de_chat", schema = "ss", indexes = {
        @Index(name = "ss_sala_de_chat_id_entidad_idx", columnList = "id_entidad"),
        @Index(name = "ss_sala_de_chat_id_estudiante_idx", columnList = "id_estudiante")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SalaDeChat {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnore
    @JoinColumn(name = "id_estudiante", nullable = false)
    @ToString.Exclude
    private Usuario estudiante;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnore
    @JoinColumn(name = "id_entidad", nullable = false)
    @ToString.Exclude
    private Entidad entidad;

    @Column(name = "fecha_creacion", nullable = false)
    private Timestamp fechaCreacion;
    
    public boolean esEstudiante(UUID usuarioId) {
        return usuarioId != null && estudiante != null && usuarioId.equals(estudiante.getId());
    }

    public boolean pertenece(Usuario usuario) {
        if (usuario == null) {
            return false;
        }
        boolean esEstudiante = esEstudiante(usuario.getId());
        boolean esEntidad = entidad != null && usuario.perteneceAEntidad(entidad.getId());
        return esEstudiante || esEntidad;
    }

    @PrePersist
    protected void onCreate() {
        if (fechaCreacion == null) {
            fechaCreacion = new Timestamp(System.currentTimeMillis());
        }
    }

}
