package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.EntidadTrazabilidad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface EntidadTrazabilidadRepository extends JpaRepository<EntidadTrazabilidad, UUID> {
    List<EntidadTrazabilidad> findByEntidad_IdOrderByFechaCambioDesc(UUID entidadId);
}
