package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.OfertaEntidad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface OfertaEntidadRepository extends JpaRepository<OfertaEntidad, UUID> {

    List<OfertaEntidad> findByEntidad_Id(UUID entidadId);

    List<OfertaEntidad> findByNombreContainingIgnoreCase(String nombre);
}
