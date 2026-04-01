package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.Municipio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MunicipioRepository extends JpaRepository<Municipio, UUID> {

    List<Municipio> findByDepartamento_Id(UUID departamentoId);

    List<Municipio> findByNombreContainingIgnoreCase(String nombre);
}
