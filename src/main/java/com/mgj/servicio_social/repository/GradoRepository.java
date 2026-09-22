package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.Grado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface GradoRepository extends JpaRepository<Grado, UUID> {
    List<Grado> findByEntidadEducativaId(UUID idEntEdu);
}
