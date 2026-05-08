package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.enums.EstadoEntidad;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface EntidadRepository extends JpaRepository<Entidad, UUID> {

    List<Entidad> findByMunicipio_Id(UUID municipioId);

    List<Entidad> findByActivo(Boolean activo);

    List<Entidad> findByTipo(String tipo);

    @EntityGraph(attributePaths = {"municipio"})
    List<Entidad> findByTipoNot(String tipo);

    List<Entidad> findByNombreContainingIgnoreCase(String nombre);

    @EntityGraph(attributePaths = {"municipio"})
    List<Entidad> findByEstado(EstadoEntidad estado);
}
