package com.mgj.servicio_social.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "ss_anuncio_lectura", 
    schema = "ss",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_anuncio_usuario_lectura",
        columnNames = {"id_anuncio", "id_usuario"}
    )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnuncioLectura implements ModeloGenerico {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "id_anuncio", nullable = false)
    private UUID idAnuncio;

    @Column(name = "id_usuario", nullable = false)
    private UUID idUsuario;

    @Column(name = "fecha_lectura", nullable = false)
    @Builder.Default
    private LocalDateTime fechaLectura = LocalDateTime.now();
}
