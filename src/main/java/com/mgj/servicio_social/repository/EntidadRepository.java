package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.Entidad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface EntidadRepository extends JpaRepository<Entidad, UUID> {

    List<Entidad> findByMunicipio_Id(UUID municipioId);

    List<Entidad> findByActivo(Boolean activo);

    List<Entidad> findByTipo(String tipo);

    List<Entidad> findByNombreContainingIgnoreCase(String nombre);
}
