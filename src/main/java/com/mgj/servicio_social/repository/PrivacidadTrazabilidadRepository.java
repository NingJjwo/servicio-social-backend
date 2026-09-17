package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.PrivacidadTrazabilidad;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PrivacidadTrazabilidadRepository extends JpaRepository<PrivacidadTrazabilidad, UUID> {
    List<PrivacidadTrazabilidad> findByUsuarioIdOrderByFechaDesc(UUID usuarioId);
}
