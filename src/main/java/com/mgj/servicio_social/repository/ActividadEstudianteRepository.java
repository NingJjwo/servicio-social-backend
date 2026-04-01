package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.ActividadEstudiante;
import com.mgj.servicio_social.model.ActividadEstudianteId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ActividadEstudianteRepository extends JpaRepository<ActividadEstudiante, ActividadEstudianteId> {

    List<ActividadEstudiante> findById_IdActividad(UUID idActividad);

    List<ActividadEstudiante> findById_IdEstudiante(UUID idEstudiante);
}
