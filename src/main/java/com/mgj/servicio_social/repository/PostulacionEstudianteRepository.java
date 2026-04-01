package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.PostulacionEstudiante;
import com.mgj.servicio_social.model.PostulacionEstudianteId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PostulacionEstudianteRepository extends JpaRepository<PostulacionEstudiante, PostulacionEstudianteId> {

    List<PostulacionEstudiante> findById_IdEstudiante(UUID idEstudiante);

    List<PostulacionEstudiante> findById_IdOfertaEntSs(UUID idOfertaEntSs);
}
