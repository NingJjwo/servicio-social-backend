package com.mgj.servicio_social.model;

import com.mgj.servicio_social.model.enums.Audiencia;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "ss_anuncio", schema = "ss")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Anuncio implements ModeloGenerico {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "titulo", nullable = false, length = 150)
    private String titulo;

    @Column(name = "contenido", nullable = false, columnDefinition = "TEXT")
    private String contenido;

    @Column(name = "fecha_publicacion", nullable = false)
    @Builder.Default
    private LocalDateTime fechaPublicacion = LocalDateTime.now();

    @Column(name = "fecha_expiracion")
    private LocalDateTime fechaExpiracion;

    @Column(name = "urgente", nullable = false)
    @Builder.Default
    private Boolean urgente = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "audiencia", nullable = false, length = 20)
    @Builder.Default
    private Audiencia audiencia = Audiencia.TODOS;

    @Column(name = "archivado", nullable = false)
    @Builder.Default
    private Boolean archivado = false;

    @Column(name = "id_creador")
    private UUID idCreador;

    @Column(name = "fecha_creacion", nullable = false)
    @Builder.Default
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    public void archivar() {
        this.archivado = true;
    }

    public void desarchivar() {
        this.archivado = false;
    }

    public void actualizar(String titulo, String contenido, LocalDateTime fechaPublicacion,
                           LocalDateTime fechaExpiracion, boolean urgente, Audiencia audiencia) {
        this.titulo = titulo;
        this.contenido = contenido;
        this.fechaPublicacion = fechaPublicacion;
        this.fechaExpiracion = fechaExpiracion;
        this.urgente = urgente;
        this.audiencia = audiencia;
    }

    public boolean esUrgente() {
        return Boolean.TRUE.equals(this.urgente);
    }

    public boolean esArchivado() {
        return Boolean.TRUE.equals(this.archivado);
    }
}
