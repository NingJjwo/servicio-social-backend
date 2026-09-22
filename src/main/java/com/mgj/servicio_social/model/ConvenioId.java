package com.mgj.servicio_social.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.UUID;

@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConvenioId implements Serializable {

    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "id_ent_edu", nullable = false)
    private UUID idEntEdu;

    @Column(name = "id_ent_ss", nullable = false)
    private UUID idEntSs;
}
