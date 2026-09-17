package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.ActividadEstudiante;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ActividadEstudianteRepository extends JpaRepository<ActividadEstudiante, UUID> {

    List<ActividadEstudiante> findByActividad_Id(UUID idActividad);

    List<ActividadEstudiante> findByEstudiante_Id(UUID idEstudiante);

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
