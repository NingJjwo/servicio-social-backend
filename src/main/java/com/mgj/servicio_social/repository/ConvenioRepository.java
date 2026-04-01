package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.Convenio;
import com.mgj.servicio_social.model.ConvenioId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ConvenioRepository extends JpaRepository<Convenio, ConvenioId> {

    List<Convenio> findByEntidadEducativa_Id(UUID entidadEducativaId);

    List<Convenio> findByEntidadSs_Id(UUID entidadSsId);

    List<Convenio> findByActivo(Boolean activo);
}
