package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.Auditoria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface AuditoriaRepository extends JpaRepository<Auditoria, UUID>, JpaSpecificationExecutor<Auditoria> {

    Page<Auditoria> findByTipoCambioIgnoreCase(String tipoCambio, Pageable pageable);

    Page<Auditoria> findByIdUsuario(UUID idUsuario, Pageable pageable);

    Page<Auditoria> findByFechaBetween(LocalDateTime desde, LocalDateTime hasta, Pageable pageable);

    List<Auditoria> findByIdUsuarioOrderByFechaDesc(UUID idUsuario);

    List<Auditoria> findAllByOrderByFechaDesc();
}
