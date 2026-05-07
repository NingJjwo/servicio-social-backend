package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.UsuarioConsentimiento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UsuarioConsentimientoRepository extends JpaRepository<UsuarioConsentimiento, UUID> {
    Optional<UsuarioConsentimiento> findByUsuarioIdAndPoliticaId(UUID usuarioId, UUID politicaId);
}
