package com.mgj.servicio_social.model;

import com.mgj.servicio_social.model.enums.TipoEvaluador;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "ss_evaluacion_retroalimentacion",
    schema = "ss",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_evaluacion_postulacion_tipo",
        columnNames = {"postulacion_id", "tipo_evaluador"}
    )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EvaluacionRetroalimentacion implements ModeloGenerico {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "postulacion_id", nullable = false)
    private UUID postulacionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_evaluador", nullable = false, length = 20)
    private TipoEvaluador tipoEvaluador;

    @Column(name = "criterio1", nullable = false)
    private Integer criterio1;

    @Column(name = "criterio2", nullable = false)
    private Integer criterio2;

    @Column(name = "criterio3", nullable = false)
    private Integer criterio3;

    @Column(name = "comentario", columnDefinition = "TEXT")
    private String comentario;

    @Column(name = "fecha_registro", nullable = false)
    @Builder.Default
    private LocalDateTime fechaRegistro = LocalDateTime.now();

    @Column(name = "anonimizado", nullable = false)
    @Builder.Default
    private Boolean anonimizado = false;

    public boolean esAnonimizado() {
        return Boolean.TRUE.equals(this.anonimizado);
    }
}
