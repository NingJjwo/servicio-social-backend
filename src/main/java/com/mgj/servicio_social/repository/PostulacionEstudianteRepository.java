package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.PostulacionEstudiante;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PostulacionEstudianteRepository extends JpaRepository<PostulacionEstudiante, UUID> {

    List<PostulacionEstudiante> findByEstudianteId(UUID idEstudiante);
    List<PostulacionEstudiante> findByOfertaEntidadId(UUID idOfertaEntSs);

    List<PostulacionEstudiante> findByEstudiante_IdAndEstado(UUID estudianteId, Boolean estado);

    List<PostulacionEstudiante> findByOfertaEntidad_Entidad_IdAndEstadoTrueAndRechazadoFalse(UUID entidadId);
}
