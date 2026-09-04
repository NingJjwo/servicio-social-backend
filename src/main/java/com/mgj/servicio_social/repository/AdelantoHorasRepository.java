package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.AdelantoHoras;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Repository
public interface AdelantoHorasRepository extends JpaRepository<AdelantoHoras, UUID> {

    List<AdelantoHoras> findByEstudiante_Id(UUID estudianteId);

    @Query("SELECT COALESCE(SUM(ah.cantidadHoras), 0) FROM AdelantoHoras ah WHERE ah.estudiante.id = :estudianteId")
    BigDecimal sumHorasAdelantadasByEstudianteId(@Param("estudianteId") UUID estudianteId);
}
