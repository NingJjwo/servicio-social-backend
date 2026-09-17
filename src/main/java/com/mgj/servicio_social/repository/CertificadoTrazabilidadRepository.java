package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.CertificadoTrazabilidad;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CertificadoTrazabilidadRepository extends JpaRepository<CertificadoTrazabilidad, UUID> {

    List<CertificadoTrazabilidad> findByEstudianteIdOrderByFechaEventoDesc(UUID estudianteId);

    boolean existsByEstudianteIdAndEvento(UUID estudianteId, String evento);
}
