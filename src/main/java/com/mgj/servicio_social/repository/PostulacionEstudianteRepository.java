package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.PostulacionEstudiante;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface PostulacionEstudianteRepository extends JpaRepository<PostulacionEstudiante, UUID> {

    @EntityGraph(attributePaths = {"ofertaEntidad.entidad"})
    List<PostulacionEstudiante> findByEstudianteId(UUID idEstudiante);

    @EntityGraph(attributePaths = {"estudiante", "estudiante.entidadEducativa", "ofertaEntidad.entidad"})
    List<PostulacionEstudiante> findByOfertaEntidadId(UUID idOfertaEntSs);

    @EntityGraph(attributePaths = {"estudiante", "estudiante.entidadEducativa", "ofertaEntidad.entidad"})
    List<PostulacionEstudiante> findByOfertaEntidadIdIn(Set<UUID> ids);

    @EntityGraph(attributePaths = {"ofertaEntidad.entidad"})
    List<PostulacionEstudiante> findByEstudiante_IdAndEstado(UUID estudianteId, Boolean estado);

    @EntityGraph(attributePaths = {"ofertaEntidad"})
    List<PostulacionEstudiante> findByEstudiante_IdAndOfertaEntidad_Id(UUID estudianteId, UUID ofertaId);
}
