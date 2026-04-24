package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.PrivacidadTrazabilidad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PrivacidadTrazabilidadRepository extends JpaRepository<PrivacidadTrazabilidad, UUID> {
    List<PrivacidadTrazabilidad> findByUsuarioIdOrderByFechaDesc(UUID usuarioId);
}
