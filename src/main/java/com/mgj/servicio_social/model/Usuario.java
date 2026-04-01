package com.mgj.servicio_social.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "ss_usuario", schema = "ss")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "identificacion", nullable = false)
    private String identificacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_tipo_identificacion", nullable = false)
    @ToString.Exclude
    private TipoIdentificacion tipoIdentificacion;

    @Column(name = "nombres", nullable = false)
    private String nombres;

    @Column(name = "apellidos", nullable = false)
    private String apellidos;

    @Column(name = "telefono", nullable = false)
    private String telefono;

    @Column(name = "direccion", nullable = false)
    private String direccion;

    @Column(name = "correo", unique = true, nullable = false)
    private String correo;

    @Column(name = "clave", nullable = false)
    private String clave;

    @Column(name = "rol", nullable = false)
    private BigDecimal rol;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ent_edu", nullable = false)
    @ToString.Exclude
    private Entidad entidadEducativa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ent_ss", nullable = false)
    @ToString.Exclude
    private Entidad entidadSs;

    @Column(name = "activo", nullable = false)
    private Boolean activo;
}