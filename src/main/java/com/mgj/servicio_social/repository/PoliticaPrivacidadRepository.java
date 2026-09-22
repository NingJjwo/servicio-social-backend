package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.PoliticaPrivacidad;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PoliticaPrivacidadRepository extends JpaRepository<PoliticaPrivacidad, UUID> {
    Optional<PoliticaPrivacidad> findFirstByActivoTrueOrderByVersionDesc();
}
