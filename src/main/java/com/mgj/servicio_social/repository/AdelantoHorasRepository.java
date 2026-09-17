package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.AdelantoHoras;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AdelantoHorasRepository extends JpaRepository<AdelantoHoras, UUID> {

    @EntityGraph(attributePaths = {"estudiante", "registradoPor"})
    List<AdelantoHoras> findByEstudiante_Id(UUID estudianteId);

    @EntityGraph(attributePaths = {"estudiante", "registradoPor"})
    List<AdelantoHoras> findByEstudiante_IdOrderByFechaRegistroDesc(UUID estudianteId);

    @EntityGraph(attributePaths = {"estudiante", "registradoPor"})
    List<AdelantoHoras> findAllByOrderByFechaRegistroDesc();
}
