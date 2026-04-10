package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.ActividadEstudiante;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ActividadEstudianteRepository extends JpaRepository<ActividadEstudiante, UUID> {

    List<ActividadEstudiante> findByActividad_Id(UUID idActividad);

    List<ActividadEstudiante> findByEstudiante_Id(UUID idEstudiante);

    boolean existsByActividad_IdAndEstudiante_Id(UUID idActividad, UUID idEstudiante);
}
