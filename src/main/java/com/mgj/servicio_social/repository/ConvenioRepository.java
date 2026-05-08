package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.Convenio;
import com.mgj.servicio_social.model.ConvenioId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface ConvenioRepository extends JpaRepository<Convenio, ConvenioId> {
    
    @Override
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {
        "entidadEducativa", "entidadSs", "entidadSs.municipio", "entidadEducativa.municipio"
    })
    List<Convenio> findAll();

    List<Convenio> findByEntidadEducativa_Id(UUID entidadEducativaId);

    List<Convenio> findByEntidadSs_Id(UUID entidadSsId);

    List<Convenio> findByActivo(Boolean activo);

    /**
     * Convenios cuya fecha de fin cae dentro del rango [inicio, fin] — para alertas de 30 días (CI-3).
     */
    List<Convenio> findByFechaFinBetweenAndActivo(LocalDate inicio, LocalDate fin, Boolean activo);

    /**
     * Convenios ya vencidos que aún están marcados como activos — para desactivación automática (CI-4).
     */
    List<Convenio> findByFechaFinBeforeAndActivo(LocalDate fecha, Boolean activo);

    /**
     * Convenios de una entidad receptora (id_ent_ss del EmbeddedId) — para verificar solapamientos.
     */
    @Query("SELECT c FROM Convenio c WHERE c.id.idEntSs = :idEntSs AND c.activo = true")
    List<Convenio> findActivosByEntidadSs(@Param("idEntSs") UUID idEntSs);
}

