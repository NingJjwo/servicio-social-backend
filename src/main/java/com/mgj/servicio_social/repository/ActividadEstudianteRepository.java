package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.ActividadEstudiante;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface ActividadEstudianteRepository extends JpaRepository<ActividadEstudiante, UUID> {

    @EntityGraph(attributePaths = {"estudiante"})
    List<ActividadEstudiante> findByActividad_Id(UUID idActividad);

    @EntityGraph(attributePaths = {"actividad", "actividad.ofertaEntidad.entidad"})
    List<ActividadEstudiante> findByEstudiante_Id(UUID idEstudiante);

    @EntityGraph(attributePaths = {"actividad", "actividad.ofertaEntidad.entidad"})
    List<ActividadEstudiante> findByEstudiante_IdIn(Set<UUID> ids);

    boolean existsByActividad_IdAndEstudiante_Id(UUID idActividad, UUID idEstudiante);

    @Query("""
        SELECT COALESCE(SUM(ae.actividad.valorHoras), 0)
            + COALESCE((SELECT SUM(ah.cantidadHoras)
                        FROM AdelantoHoras ah
                        WHERE ah.estudiante.id = :estudianteId), 0)
        FROM ActividadEstudiante ae
        WHERE ae.estudiante.id = :estudianteId
          AND ae.asistencia = true
        """)
    BigDecimal sumHorasValidadasByEstudianteId(@Param("estudianteId") UUID estudianteId);

    Optional<ActividadEstudiante> findByActividad_IdAndEstudiante_Id(UUID idActividad, UUID idEstudiante);
}
