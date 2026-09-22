package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.OfertaEntidad;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface OfertaEntidadRepository extends JpaRepository<OfertaEntidad, UUID> {

    @EntityGraph(attributePaths = {"entidad.municipio.departamento"})
    List<OfertaEntidad> findByEntidad_Id(UUID entidadId);

    @Override
    @EntityGraph(attributePaths = {"entidad.municipio.departamento"})
    List<OfertaEntidad> findAll();

    List<OfertaEntidad> findByNombreContainingIgnoreCase(String nombre);
}
