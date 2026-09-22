package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.Configuracion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ConfiguracionRepository extends JpaRepository<Configuracion, String> {
    Optional<Configuracion> findByClave(String clave);
}
