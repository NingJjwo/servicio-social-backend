package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.Anuncio;
import com.mgj.servicio_social.model.enums.Audiencia;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface AnuncioRepository extends JpaRepository<Anuncio, UUID> {

    @Query("""
            SELECT a FROM Anuncio a
            WHERE (a.archivado = false OR a.archivado IS NULL)
            AND a.fechaPublicacion <= :ahora
            AND (a.fechaExpiracion IS NULL OR a.fechaExpiracion > :ahora)
            AND (:audiencia IS NULL OR a.audiencia = com.mgj.servicio_social.model.enums.Audiencia.TODOS OR a.audiencia = :audiencia)
            ORDER BY a.urgente DESC, a.fechaPublicacion DESC
            """)
    List<Anuncio> findActiveAnnouncements(
            @Param("ahora") LocalDateTime ahora,
            @Param("audiencia") Audiencia audiencia);

    List<Anuncio> findAllByOrderByFechaCreacionDesc();

    @Modifying
    @Query("UPDATE Anuncio a SET a.archivado = true WHERE a.archivado = false AND a.fechaExpiracion IS NOT NULL AND a.fechaExpiracion <= :ahora")
    int archiveExpiredAnnouncements(@Param("ahora") LocalDateTime ahora);
}
