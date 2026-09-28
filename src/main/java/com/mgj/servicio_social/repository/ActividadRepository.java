package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.Actividad;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ActividadRepository extends JpaRepository<Actividad, UUID> {

    List<Actividad> findByOfertaEntidad_Id(UUID ofertaEntidadId);

    List<Actividad> findByOfertaEntidad_Entidad_Id(UUID entidadId);
}
