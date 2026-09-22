package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.Municipio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MunicipioRepository extends JpaRepository<Municipio, UUID> {

    List<Municipio> findByDepartamento_IdOrderByNombreAsc(UUID departamentoId);
}
