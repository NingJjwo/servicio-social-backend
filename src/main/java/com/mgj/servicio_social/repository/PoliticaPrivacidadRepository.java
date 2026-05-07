package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.PoliticaPrivacidad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PoliticaPrivacidadRepository extends JpaRepository<PoliticaPrivacidad, UUID> {
    Optional<PoliticaPrivacidad> findFirstByActivoTrueOrderByVersionDesc();
}
