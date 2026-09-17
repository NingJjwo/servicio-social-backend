package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.TipoIdentificacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TipoIdentificacionRepository extends JpaRepository<TipoIdentificacion, UUID> {

    Optional<TipoIdentificacion> findByTipo(String tipo);
}
