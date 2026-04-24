package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.CertificadoTrazabilidad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Repositorio de trazabilidad del certificado (HUSSO-08, CI-3).
 */
@Repository
public interface CertificadoTrazabilidadRepository extends JpaRepository<CertificadoTrazabilidad, UUID> {

    /** Recupera todos los eventos de un estudiante, del más reciente al más antiguo. */
    List<CertificadoTrazabilidad> findByEstudianteIdOrderByFechaEventoDesc(UUID estudianteId);

    /** Verifica si ya existe al menos un evento de generación para evitar duplicados en la misma sesión. */
    boolean existsByEstudianteIdAndEvento(UUID estudianteId, String evento);
}
