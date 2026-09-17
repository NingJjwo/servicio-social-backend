package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.Auditoria;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AuditoriaRepository extends JpaRepository<Auditoria, UUID>, JpaSpecificationExecutor<Auditoria> {

    List<Auditoria> findByIdUsuarioOrderByFechaDesc(UUID idUsuario);
}
