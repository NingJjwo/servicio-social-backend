package com.mgj.servicio_social.model;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "ss_entidad", schema = "ss")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Entidad implements ModeloGenerico {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "\"NIT\"", nullable = false)
    private String nit;

    @Column(name = "image", nullable = true)
    private String image;

    @Column(name = "nombre", nullable = false)
    private String nombre;

    @Column(name = "direccion", nullable = false)
    private String direccion;

    @Column(name = "telefono", nullable = false)
    private String telefono;

    @Column(name = "caracter", nullable = false)
    private String caracter;

    @Column(name = "tipo", nullable = false)
    private String tipo;

    @Column(name = "activo", nullable = false)
    private Boolean activo;

    @Column(name = "meta_horas")
    private Double metaHoras;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_municipio", nullable = false)
    @ToString.Exclude
    private Municipio municipio;
}
