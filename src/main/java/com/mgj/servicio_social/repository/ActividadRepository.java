package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.Actividad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ActividadRepository extends JpaRepository<Actividad, UUID> {

    List<Actividad> findByOfertaEntidad_Id(UUID ofertaEntidadId);

    List<Actividad> findByTipo(String tipo);
}
