package com.mgj.servicio_social.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "ss_usuario_consentimiento", schema = "ss", 
       uniqueConstraints = @UniqueConstraint(columnNames = {"id_usuario", "id_politica"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UsuarioConsentimiento {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_politica", nullable = false)
    private PoliticaPrivacidad politica;

    @Column(name = "fecha_aceptacion", nullable = false)
    private LocalDateTime fechaAceptacion;

    @Column(name = "es_menor", nullable = false)
    private Boolean esMenor;

    @Column(name = "acudiente_nombre")
    private String acudienteNombre;

    @Column(name = "ip_direccion", length = 45)
    private String ipDireccion;

    @PrePersist
    protected void onCreate() {
        fechaAceptacion = LocalDateTime.now();
        if (esMenor == null) esMenor = false;
    }
}
