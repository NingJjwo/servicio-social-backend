package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.CertificadoTrazabilidad;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface CertificadoTrazabilidadRepository extends JpaRepository<CertificadoTrazabilidad, UUID> {

    List<CertificadoTrazabilidad> findByEstudianteIdOrderByFechaEventoDesc(UUID estudianteId);

    boolean existsByEstudianteIdAndEvento(UUID estudianteId, String evento);

    @Query("SELECT DISTINCT ct.estudianteId FROM CertificadoTrazabilidad ct WHERE ct.estudianteId IN :estudianteIds AND ct.evento = :evento")
    Set<UUID> findEstudianteIdsByEvento(@Param("estudianteIds") Set<UUID> estudianteIds, @Param("evento") String evento);
}
