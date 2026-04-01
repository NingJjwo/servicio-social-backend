package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.TipoIdentificacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TipoIdentificacionRepository extends JpaRepository<TipoIdentificacion, UUID> {

    Optional<TipoIdentificacion> findByTipo(String tipo);
}
