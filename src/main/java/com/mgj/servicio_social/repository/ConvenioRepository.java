package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.Convenio;
import com.mgj.servicio_social.model.ConvenioId;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface ConvenioRepository extends JpaRepository<Convenio, ConvenioId> {

    @Override
    @EntityGraph(attributePaths = {
        "entidadEducativa", "entidadSs", "entidadSs.municipio", "entidadEducativa.municipio"
    })
    List<Convenio> findAll();

    @EntityGraph(attributePaths = {
            "entidadEducativa", "entidadSs", "entidadSs.municipio", "entidadEducativa.municipio"
    })
    List<Convenio> findByEntidadEducativa_Id(UUID entidadEducativaId);

    @EntityGraph(attributePaths = {
            "entidadEducativa", "entidadSs", "entidadSs.municipio", "entidadEducativa.municipio"
    })
    List<Convenio> findByEntidadSs_Id(UUID entidadSsId);

    List<Convenio> findByActivo(Boolean activo);

    List<Convenio> findByFechaFinBetweenAndActivo(LocalDate inicio, LocalDate fin, Boolean activo);

    List<Convenio> findByFechaFinBeforeAndActivo(LocalDate fecha, Boolean activo);

    @Query("SELECT c FROM Convenio c WHERE c.id.idEntSs = :idEntSs AND c.activo = true")
    List<Convenio> findActivosByEntidadSs(@Param("idEntSs") UUID idEntSs);
}

