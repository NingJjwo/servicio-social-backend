package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.EntidadTrazabilidad;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EntidadTrazabilidadRepository extends JpaRepository<EntidadTrazabilidad, UUID> {
    List<EntidadTrazabilidad> findByEntidad_IdOrderByFechaCambioDesc(UUID entidadId);
}
