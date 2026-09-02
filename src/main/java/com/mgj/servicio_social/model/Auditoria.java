package com.mgj.servicio_social.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "ss_auditoria", schema = "ss")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Auditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /**
     * ID del usuario de la base de datos (ss_usuario.id).
     * Para usuarios creados vía registro, coincide con el UUID de Keycloak.
     * Para usuarios creados manualmente en Keycloak (ej. Admins), se obtiene
     * del atributo personalizado "id" configurado en el usuario de Keycloak.
     */
    @Column(name = "id_usuario", nullable = false)
    private UUID idUsuario;

    /**
     * Tipo de operación: CREACION, EDICION, ELIMINACION, CAMBIO_ESTADO, CAMBIO_ROL
     */
    @Column(name = "tipo_cambio", nullable = false, length = 255)
    private String tipoCambio;

    /**
     * Descripción del cambio: entidad afectada, campos modificados,
     * valores anteriores y nuevos.
     */
    @Column(name = "cambio", nullable = false, length = 255)
    private String cambio;

    @Column(name = "fecha", nullable = false)
    @Builder.Default
    private LocalDateTime fecha = LocalDateTime.now();
}
