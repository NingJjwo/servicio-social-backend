package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.Departamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DepartamentoRepository extends JpaRepository<Departamento, UUID> {

    List<Departamento> findAllByOrderByNombreAsc();
}
