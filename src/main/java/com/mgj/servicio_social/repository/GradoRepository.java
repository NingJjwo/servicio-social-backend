package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.Grado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface GradoRepository extends JpaRepository<Grado, UUID> {
    List<Grado> findByEntidadEducativaId(UUID idEntEdu);
}
