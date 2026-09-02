package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.EvaluacionRetroalimentacion;
import com.mgj.servicio_social.model.enums.TipoEvaluador;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EvaluacionRetroalimentacionRepository
        extends JpaRepository<EvaluacionRetroalimentacion, UUID> {

    boolean existsByPostulacionIdAndTipoEvaluador(UUID postulacionId, TipoEvaluador tipoEvaluador);

    Optional<EvaluacionRetroalimentacion> findByPostulacionIdAndTipoEvaluador(
            UUID postulacionId, TipoEvaluador tipoEvaluador);

    List<EvaluacionRetroalimentacion> findByPostulacionId(UUID postulacionId);


    @Query("SELECT COUNT(e) FROM EvaluacionRetroalimentacion e WHERE e.tipoEvaluador = :tipo")
    long countByTipo(@Param("tipo") TipoEvaluador tipo);

    @Query("SELECT COALESCE(AVG(e.criterio1), 0.0) FROM EvaluacionRetroalimentacion e WHERE e.tipoEvaluador = :tipo")
    double avgCriterio1(@Param("tipo") TipoEvaluador tipo);

    @Query("SELECT COALESCE(AVG(e.criterio2), 0.0) FROM EvaluacionRetroalimentacion e WHERE e.tipoEvaluador = :tipo")
    double avgCriterio2(@Param("tipo") TipoEvaluador tipo);

    @Query("SELECT COALESCE(AVG(e.criterio3), 0.0) FROM EvaluacionRetroalimentacion e WHERE e.tipoEvaluador = :tipo")
    double avgCriterio3(@Param("tipo") TipoEvaluador tipo);

    @Query("""
            SELECT e FROM EvaluacionRetroalimentacion e
            WHERE e.postulacionId IN (
                SELECT p.id FROM PostulacionEstudiante p
                WHERE p.ofertaEntidad.entidad.id = :entidadId
            )
            AND e.tipoEvaluador = :tipo
            """)
    List<EvaluacionRetroalimentacion> findByEntidadIdAndTipo(
            @Param("entidadId") UUID entidadId,
            @Param("tipo")      TipoEvaluador tipo);
}
