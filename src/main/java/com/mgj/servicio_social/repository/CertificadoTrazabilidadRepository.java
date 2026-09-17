package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.CertificadoTrazabilidad;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CertificadoTrazabilidadRepository extends JpaRepository<CertificadoTrazabilidad, UUID> {

    List<CertificadoTrazabilidad> findByEstudianteIdOrderByFechaEventoDesc(UUID estudianteId);

    boolean existsByEstudianteIdAndEvento(UUID estudianteId, String evento);
}
