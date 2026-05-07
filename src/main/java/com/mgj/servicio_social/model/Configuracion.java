package com.mgj.servicio_social.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "ss_configuracion", schema = "ss")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Configuracion implements ModeloGenerico {

    @Id
    @Column(name = "clave", nullable = false)
    private String clave;

    @Column(name = "valor", nullable = false)
    private String valor;

    @Column(name = "descripcion")
    private String descripcion;
}
